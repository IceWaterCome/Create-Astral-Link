package io.github.icewatercome.astrallink.oxygen;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/** Helpers for the oxygen fluid in tanks and items. */
public final class OxygenFluids {
    /** Ad Astra's oxygen tag: its own oxygen and every {@code #c:oxygen} fluid. */
    public static final TagKey<Fluid> OXYGEN =
            TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("ad_astra", "oxygen"));

    private OxygenFluids() {}

    /** Up to {@code amount} mB of the first oxygen fluid in the handler, or an empty stack. */
    public static FluidStack drain(IFluidHandler handler, int amount, FluidAction action) {
        if (amount <= 0) {
            return FluidStack.EMPTY;
        }
        for (int i = 0; i < handler.getTanks(); i++) {
            FluidStack inTank = handler.getFluidInTank(i);
            if (!inTank.isEmpty() && inTank.is(OXYGEN)) {
                return handler.drain(inTank.copyWithAmount(amount), action);
            }
        }
        return FluidStack.EMPTY;
    }

    /** True for single items that hold fluid, other than buckets. */
    public static boolean isContainer(ItemStack stack) {
        return !stack.isEmpty() && !(stack.getItem() instanceof BucketItem)
                && stack.getCapability(Capabilities.FluidHandler.ITEM) != null;
    }

    /**
     * Moves oxygen from {@code source} into the item.
     *
     * @return the item after filling and the amount moved, or null if nothing was moved
     */
    public static Filled fill(ItemStack stack, IFluidHandler source, int amount) {
        if (stack.getCount() != 1 || !isContainer(stack)) {
            return null;
        }
        FluidStack available = drain(source, amount, FluidAction.SIMULATE);
        if (available.isEmpty()) {
            return null;
        }
        IFluidHandlerItem item = stack.getCapability(Capabilities.FluidHandler.ITEM);
        int moved = item.fill(available.copy(), FluidAction.EXECUTE);
        if (moved <= 0) {
            return null;
        }
        drain(source, moved, FluidAction.EXECUTE);
        return new Filled(item.getContainer(), moved);
    }

    /** Ad Astra's own oxygen fluid: what the separator makes. */
    public static Fluid oxygen() {
        return BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("ad_astra", "oxygen"));
    }

    /** True if the item takes no more oxygen. */
    public static boolean isFull(ItemStack stack) {
        if (stack.getCount() != 1 || !isContainer(stack)) {
            return true;
        }
        IFluidHandlerItem item = stack.copy().getCapability(Capabilities.FluidHandler.ITEM);
        return item == null || item.fill(new FluidStack(oxygen(), 1), FluidAction.SIMULATE) <= 0;
    }

    public record Filled(ItemStack stack, int amount) {}
}
