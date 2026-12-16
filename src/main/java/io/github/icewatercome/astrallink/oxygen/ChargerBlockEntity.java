package io.github.icewatercome.astrallink.oxygen;

import io.github.icewatercome.astrallink.AstralLinkConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/**
 * The oxygen charger: moves oxygen from its tank into oxygen containers. It fills the item put
 * into it, and what players and armor stands in the 3x3x3 blocks in front of it wear and hold
 * (space suits, gas tanks). The rate grows with its speed.
 */
public class ChargerBlockEntity extends TankAttachmentBlockEntity {
    /** Ticks between two rounds of charging. */
    private static final int INTERVAL = 5;

    public enum Status { STOPPED, NO_TANK, NO_OXYGEN, IDLE, CHARGING }

    private ItemStack held = ItemStack.EMPTY;
    private Status status = Status.STOPPED;

    private final IItemHandler itemHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return held;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!held.isEmpty() || !isItemValid(slot, stack)) {
                return stack;
            }
            if (!simulate) {
                setHeldItem(stack.copyWithCount(1));
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        /** Only full items leave, so that a funnel or hopper takes them when they are done. */
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount < 1 || held.isEmpty() || !OxygenFluids.isFull(held)) {
                return ItemStack.EMPTY;
            }
            ItemStack out = held.copy();
            if (!simulate) {
                setHeldItem(ItemStack.EMPTY);
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return OxygenFluids.isContainer(stack);
        }
    };

    public ChargerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public IItemHandler itemHandler() {
        return itemHandler;
    }

    public ItemStack heldItem() {
        return held;
    }

    /** Puts an item into the charger and returns the one that was in it. */
    public ItemStack swapHeldItem(ItemStack stack) {
        ItemStack old = held;
        setHeldItem(stack);
        return old;
    }

    private void setHeldItem(ItemStack stack) {
        held = stack;
        setChanged();
        sendData();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || staggeredTime() % INTERVAL != 0) {
            return;
        }
        Status now = charge();
        if (now != status) {
            status = now;
            sendData();
        }
    }

    private Status charge() {
        float speed = Math.abs(getSpeed());
        if (speed == 0) {
            return Status.STOPPED;
        }
        IFluidHandler tank = tank();
        if (tank == null) {
            return Status.NO_TANK;
        }
        int budget = Math.max(1, Math.round(speed * AstralLinkConfig.CHARGER_MB_PER_RPM.get().floatValue() * INTERVAL));
        int left = budget;

        OxygenFluids.Filled filled = OxygenFluids.fill(held, tank, left);
        if (filled != null) {
            left -= filled.amount();
            // The comparison of the stacks decides whether clients need the new one
            held = filled.stack();
            setChanged();
            sendData();
        }

        AABB zone = new AABB(worldPosition.relative(facing(), 2)).inflate(1);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, zone,
                e -> e.isAlive() && (e instanceof Player || e instanceof ArmorStand))) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (left <= 0) {
                    break;
                }
                filled = OxygenFluids.fill(entity.getItemBySlot(slot), tank, left);
                if (filled != null) {
                    left -= filled.amount();
                    if (filled.stack() != entity.getItemBySlot(slot)) {
                        entity.setItemSlot(slot, filled.stack());
                    }
                    if (level instanceof ServerLevel server && level.getGameTime() % 4 == 0) {
                        server.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY(0.6), entity.getZ(),
                                2, 0.2, 0.2, 0.2, 0.01);
                    }
                }
            }
        }
        if (left < budget) {
            return Status.CHARGING;
        }
        return OxygenFluids.drain(tank, 1, IFluidHandler.FluidAction.SIMULATE).isEmpty()
                ? Status.NO_OXYGEN : Status.IDLE;
    }

    @Override
    public void destroy() {
        if (level != null && !level.isClientSide && !held.isEmpty()) {
            Block.popResource(level, worldPosition, held);
            held = ItemStack.EMPTY;
        }
        super.destroy();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (!held.isEmpty()) {
            tag.put("Held", held.save(registries));
        }
        tag.putInt("Status", status.ordinal());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        held = ItemStack.parseOptional(registries, tag.getCompound("Held"));
        status = Status.values()[Math.floorMod(tag.getInt("Status"), Status.values().length)];
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        addHeader(tooltip, "charger");
        switch (status) {
            case STOPPED -> addLine(tooltip, ChatFormatting.GRAY, "stopped");
            case NO_TANK -> addLine(tooltip, ChatFormatting.RED, "no_tank");
            case NO_OXYGEN -> addLine(tooltip, ChatFormatting.RED, "no_oxygen");
            case IDLE -> addLine(tooltip, ChatFormatting.GRAY, "charger.idle");
            case CHARGING -> addLine(tooltip, ChatFormatting.AQUA, "charger.charging");
        }
        return true;
    }
}
