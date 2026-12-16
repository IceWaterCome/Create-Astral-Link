package io.github.icewatercome.astrallink.oxygen;

import earth.terrarium.adastra.api.systems.OxygenApi;
import earth.terrarium.adastra.api.systems.TemperatureApi;
import earth.terrarium.adastra.common.config.MachineConfig;
import earth.terrarium.adastra.common.utils.floodfill.FloodFill3D;
import io.github.icewatercome.astrallink.AstralLinkConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The oxygen ventilator: Ad Astra's oxygen distributor as a kinetic machine. While it turns and
 * its tank holds oxygen, it fills the space in front of it with oxygen, using Ad Astra's own
 * flood fill and oxygen data, so everything that checks Ad Astra's oxygen sees it.
 *
 * <p>The number of blocks it can fill grows with its speed. Oxygen is paid once a second for the
 * second to come; the space is searched again every {@code distributionRefreshRate} ticks of Ad
 * Astra's config.
 */
public class VentilatorBlockEntity extends TankAttachmentBlockEntity {
    /** The temperature Ad Astra's distributor keeps, in degrees Celsius. */
    private static final short ROOM_TEMPERATURE = 22;

    public enum Status { STOPPED, NO_TANK, NO_OXYGEN, RUNNING }

    /** The blocks this ventilator has set to oxygen; saved, so that they can be cleared later. */
    private final Set<BlockPos> blocks = new HashSet<>();
    private Status status = Status.STOPPED;
    private boolean refreshNow;
    /** Synced for the goggles. */
    private int blockCount;
    private int blockLimit;

    public VentilatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) {
            return;
        }
        long time = staggeredTime();
        if (time % 20 == 0 || refreshNow && status != Status.RUNNING) {
            Status next = payForSecond();
            if (next != Status.RUNNING && !blocks.isEmpty()) {
                clear();
            }
            if (next == Status.RUNNING && status != Status.RUNNING) {
                refreshNow = true;
            }
            setStatus(next);
        }
        if (status == Status.RUNNING
                && (refreshNow || time % Math.max(1, MachineConfig.distributionRefreshRate) == 0)) {
            refresh();
        }
        refreshNow = false;
    }

    /** Takes a second's worth of oxygen from the tank. */
    private Status payForSecond() {
        if (getSpeed() == 0) {
            return Status.STOPPED;
        }
        IFluidHandler tank = tank();
        if (tank == null) {
            return Status.NO_TANK;
        }
        int needed = oxygenPerTick(blocks.size()) * 20;
        if (OxygenFluids.drain(tank, needed, FluidAction.SIMULATE).getAmount() < needed) {
            return Status.NO_OXYGEN;
        }
        OxygenFluids.drain(tank, needed, FluidAction.EXECUTE);
        return Status.RUNNING;
    }

    /** Oxygen in mB a tick for the given number of filled blocks: Ad Astra's distributor formula. */
    public static int oxygenPerTick(int blockCount) {
        return Math.max(1, blockCount / AstralLinkConfig.VENTILATOR_BLOCKS_PER_MB.get());
    }

    private int limit() {
        int bySpeed = (int) (Math.abs(getSpeed()) * AstralLinkConfig.VENTILATOR_BLOCKS_PER_RPM.get());
        return Math.max(1, Math.min(MachineConfig.maxDistributionBlocks, bySpeed));
    }

    /** Searches the space in front again and moves the oxygen to it. */
    private void refresh() {
        int limit = limit();
        BlockPos start = worldPosition.relative(facing());
        Set<BlockPos> found = level.getBlockState(start).isCollisionShapeFullBlock(level, start)
                ? Set.of()
                : FloodFill3D.run(level, start, limit, FloodFill3D.TEST_FULL_SEAL, false);
        // All of them, not only the new ones: another machine that stopped may have cleared some
        OxygenApi.API.setOxygen(level, found, true);
        TemperatureApi.API.setTemperature(level, found, ROOM_TEMPERATURE);
        blocks.removeAll(found);
        clear();
        blocks.addAll(found);
        setChanged();
        if (blockCount != blocks.size() || blockLimit != limit) {
            blockCount = blocks.size();
            blockLimit = limit;
            sendData();
        }
    }

    /** Gives the blocks in {@link #blocks} back to the planet's own oxygen and temperature. */
    private void clear() {
        if (level != null && !level.isClientSide && !blocks.isEmpty()) {
            OxygenApi.API.removeOxygen(level, blocks);
            TemperatureApi.API.removeTemperature(level, blocks);
        }
        blocks.clear();
        setChanged();
    }

    private void setStatus(Status next) {
        if (next == status && (next == Status.RUNNING || blockCount == 0)) {
            return;
        }
        status = next;
        if (next != Status.RUNNING) {
            blockCount = 0;
        }
        setChanged();
        sendData();
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        refreshNow = true;
    }

    @Override
    public void destroy() {
        clear();
        super.destroy();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Status", status.ordinal());
        tag.putInt("BlockCount", blockCount);
        tag.putInt("BlockLimit", blockLimit);
        if (!clientPacket) {
            tag.putLongArray("Blocks", blocks.stream().mapToLong(BlockPos::asLong).toArray());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        status = Status.values()[Math.floorMod(tag.getInt("Status"), Status.values().length)];
        blockCount = tag.getInt("BlockCount");
        blockLimit = tag.getInt("BlockLimit");
        if (!clientPacket) {
            blocks.clear();
            for (long pos : tag.getLongArray("Blocks")) {
                blocks.add(BlockPos.of(pos));
            }
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        addHeader(tooltip, "ventilator");
        switch (status) {
            case STOPPED -> addLine(tooltip, ChatFormatting.GRAY, "stopped");
            case NO_TANK -> addLine(tooltip, ChatFormatting.RED, "no_tank");
            case NO_OXYGEN -> addLine(tooltip, ChatFormatting.RED, "no_oxygen");
            case RUNNING -> {
                addLine(tooltip, ChatFormatting.AQUA, "ventilator.blocks", blockCount, blockLimit);
                addLine(tooltip, ChatFormatting.AQUA, "oxygen_use", oxygenPerTick(blockCount) * 20);
                if (blockCount >= blockLimit) {
                    addLine(tooltip, ChatFormatting.GOLD, "ventilator.not_sealed");
                }
            }
        }
        return true;
    }
}
