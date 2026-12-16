package io.github.icewatercome.astrallink.oxygen;

import io.github.icewatercome.astrallink.AstralLinkConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The water separator: takes water from pipes on any side but the tank's, and turns it into oxygen
 * that goes straight into the tank it sits on. The output grows with its speed.
 */
public class SeparatorBlockEntity extends TankAttachmentBlockEntity {
    private static final int WATER_CAPACITY = 4000;
    /** Oxygen in mB that may wait for room in the tank; more is not made ahead. */
    private static final float MAX_BACKLOG = 20;

    public enum Status { STOPPED, NO_TANK, NO_WATER, TANK_FULL, RUNNING }

    private final FluidTank water = new FluidTank(WATER_CAPACITY, stack -> stack.is(FluidTags.WATER)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    /** Oxygen worked for but not yet put into the tank, in mB. */
    private float backlog;
    private int madeThisSecond;
    private Status status = Status.STOPPED;
    /** Oxygen made in the last second, in mB; synced for the goggles. */
    private int rate;
    private int syncedWater;

    public SeparatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The water input, on every side but the one the tank is on. */
    @Nullable
    public IFluidHandler waterHandler(@Nullable Direction side) {
        return side == facing().getOpposite() ? null : water;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) {
            return;
        }
        Status now = work();
        if (staggeredTime() % 20 == 0) {
            if (now != status || madeThisSecond != rate || water.getFluidAmount() != syncedWater) {
                status = now;
                syncedWater = water.getFluidAmount();
                rate = madeThisSecond;
                sendData();
            }
            madeThisSecond = 0;
        }
    }

    private Status work() {
        float speed = Math.abs(getSpeed());
        if (speed == 0) {
            backlog = 0;
            return Status.STOPPED;
        }
        IFluidHandler tank = tank();
        if (tank == null) {
            backlog = 0;
            return Status.NO_TANK;
        }
        backlog = Math.min(MAX_BACKLOG, backlog + speed / AstralLinkConfig.SEPARATOR_RPM_PER_MB.get().floatValue());
        int wanted = (int) backlog;
        if (wanted == 0) {
            return Status.RUNNING;
        }
        int waterPerOxygen = AstralLinkConfig.SEPARATOR_WATER_PER_OXYGEN.get();
        int amount = Math.min(wanted, water.getFluidAmount() / waterPerOxygen);
        if (amount == 0) {
            return Status.NO_WATER;
        }
        amount = tank.fill(new FluidStack(OxygenFluids.oxygen(), amount), FluidAction.SIMULATE);
        if (amount == 0) {
            return Status.TANK_FULL;
        }
        water.drain(amount * waterPerOxygen, FluidAction.EXECUTE);
        tank.fill(new FluidStack(OxygenFluids.oxygen(), amount), FluidAction.EXECUTE);
        backlog -= amount;
        madeThisSecond += amount;
        return Status.RUNNING;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Water", water.writeToNBT(registries, new CompoundTag()));
        tag.putInt("Status", status.ordinal());
        tag.putInt("Rate", rate);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        water.readFromNBT(registries, tag.getCompound("Water"));
        status = Status.values()[Math.floorMod(tag.getInt("Status"), Status.values().length)];
        rate = tag.getInt("Rate");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        addHeader(tooltip, "separator");
        switch (status) {
            case STOPPED -> addLine(tooltip, ChatFormatting.GRAY, "stopped");
            case NO_TANK -> addLine(tooltip, ChatFormatting.RED, "no_tank");
            case NO_WATER -> addLine(tooltip, ChatFormatting.RED, "separator.no_water");
            case TANK_FULL -> addLine(tooltip, ChatFormatting.GOLD, "separator.tank_full");
            case RUNNING -> addLine(tooltip, ChatFormatting.AQUA, "separator.rate", rate);
        }
        addLine(tooltip, ChatFormatting.GRAY, "separator.water", water.getFluidAmount(), WATER_CAPACITY);
        return true;
    }
}
