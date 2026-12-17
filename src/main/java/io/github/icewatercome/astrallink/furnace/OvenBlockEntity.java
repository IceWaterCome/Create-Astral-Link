package io.github.icewatercome.astrallink.furnace;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import io.github.icewatercome.astrallink.AstralLinkConfig;
import io.github.icewatercome.astrallink.CreateAstralLink;
import io.github.icewatercome.astrallink.ModContent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The controller of a coke oven or a blast furnace. It holds the inputs, the product and the fluid
 * of the whole structure, checks once a second that the bricks are in place, and works through
 * its recipes. It needs no fuel.
 *
 * <ul>
 * <li>A coke oven may be built taller than three layers; every extra layer lets it work on one
 * more item at the same time. A Create fluid tank in the middle of its back wall is part of the
 * structure; once a second the oven moves its creosote into it. Blaze Burners under its bottom
 * layer make it work faster.</li>
 * <li>A blast furnace works faster while blowers in its wall are turning. Up to three count.</li>
 * </ul>
 */
public class OvenBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    public static final int TANK_CAPACITY = 8000;
    /** The blower speed that gives the whole boost; faster does nothing more. */
    public static final float FULL_BLAST_RPM = 256;
    /** Blowers a furnace uses; more of them do nothing. */
    public static final int MAX_BLOWERS = 3;
    private static final String LANG = CreateAstralLink.MOD_ID + ".goggles.";

    public enum Status { INCOMPLETE, IDLE, OUTPUT_FULL, RUNNING }

    private final OvenKind kind;
    private final ItemStackHandler inputs;
    private final ItemStackHandler output = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            contentsChanged = true;
        }
    };
    private final FluidTank tank = new FluidTank(TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            contentsChanged = true;
        }
    };
    private final IItemHandler automation = new Automation();
    private final IFluidHandler drainOnly = new DrainOnly();

    private boolean formed;
    private boolean checked;
    /** Layers of the structure while it is complete, else 0. Known on both sides. */
    private int height;
    /** The bricks claimed while the structure is complete. */
    private List<BlockPos> bricks = List.of();
    /** The blowers among the bricks that the structure uses, at most {@link #MAX_BLOWERS}. */
    private List<BlockPos> blowers = List.of();
    /** The speed the heat below gives, in percent. */
    private int heatPercent = 100;
    /** The fluid tanks among the bricks. */
    private List<BlockPos> tanks = List.of();
    @Nullable
    private OvenRecipe current;
    /** Work done on the current batch, in ticks at the speed without blowers. */
    private float progress;
    private int totalTime;
    /** The working speed in percent of the speed without blowers. Known on both sides. */
    private int speedPercent = 100;
    private Status status = Status.INCOMPLETE;
    private boolean contentsChanged;

    public OvenBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        kind = ((OvenBlock) state.getBlock()).kind();
        inputs = new ItemStackHandler(kind.inputSlots()) {
            @Override
            protected void onContentsChanged(int slot) {
                contentsChanged = true;
            }
        };
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public OvenKind kind() {
        return kind;
    }

    /** Whether all bricks are in place. Known on both sides. */
    public boolean isFormed() {
        return formed;
    }

    /** Layers of the complete structure; the smallest size while it is incomplete. */
    public int height() {
        return formed ? height : kind.minHeight();
    }

    /** Inserts into the input slots and extracts from the product slot. */
    public IItemHandler itemHandler() {
        return automation;
    }

    /** Lets the fluid out; nothing can be put in. */
    public IFluidHandler fluidHandler() {
        return drainOnly;
    }

    private Direction facing() {
        return getBlockState().getValue(OvenBlock.FACING);
    }

    // ---- structure

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) {
            return;
        }
        long time = level.getGameTime() + (worldPosition.asLong() & 0xFFFF);
        boolean second = time % 20 == 0;
        if (!checked || second) {
            checked = true;
            checkStructure();
            if (formed && !tank.isEmpty()) {
                pushFluid();
            }
        }
        int speed = formed ? currentSpeed() : 100;
        Status now = formed ? work(speed) : Status.INCOMPLETE;
        if (!formed) {
            progress = 0;
        }
        boolean lit = now == Status.RUNNING;
        if (getBlockState().getValue(OvenBlock.LIT) != lit) {
            level.setBlock(worldPosition, getBlockState().setValue(OvenBlock.LIT, lit), Block.UPDATE_ALL);
        }
        if (now != status || contentsChanged || second && (lit || speed != speedPercent)) {
            status = now;
            speedPercent = speed;
            contentsChanged = false;
            notifyUpdate();
        }
    }

    /**
     * Looks for the layers of bricks: all of the smallest size, then as many more complete layers on
     * top as the kind allows. A layer that another structure owns ends the search.
     */
    private void checkStructure() {
        Direction facing = facing();
        List<BlockPos> found = new ArrayList<>();
        int layers = 0;
        for (; layers < kind.maxHeight(); layers++) {
            List<BlockPos> layer = kind.layer(worldPosition, facing, layers);
            if (!isLayer(layer, facing, layers >= kind.minHeight())) {
                break;
            }
            found.addAll(layer);
        }
        if (layers < kind.minHeight()) {
            found = List.of();
            layers = 0;
        }
        if (!found.equals(bricks)) {
            Set<BlockPos> affected = new HashSet<>(bricks);
            OvenStructures.release(level, worldPosition, bricks);
            if (found.isEmpty() || !OvenStructures.claim(level, worldPosition, found)) {
                found = List.of();
                layers = 0;
            }
            affected.addAll(found);
            formed = !found.isEmpty();
            height = layers;
            bricks = found;
            contentsChanged = true;
            // Funnels and pipes on the bricks have to look for the inventory again
            level.invalidateCapabilities(worldPosition);
            affected.forEach(level::invalidateCapabilities);
        }
        // A blower or a tank may have taken the place of a brick, or the other way round
        List<BlockPos> foundBlowers = new ArrayList<>();
        List<BlockPos> foundTanks = new ArrayList<>();
        for (BlockPos pos : bricks) {
            BlockState state = level.getBlockState(pos);
            if (state.is(ModContent.BLOWER.get())) {
                if (foundBlowers.size() < MAX_BLOWERS) {
                    foundBlowers.add(pos);
                }
            } else if (FluidTankBlock.isTank(state)) {
                foundTanks.add(pos);
            }
        }
        rankBlowers(foundBlowers);
        tanks = foundTanks;
        heatPercent = formed && kind == OvenKind.COKE_OVEN ? heatBelow(facing) : 100;
    }

    /** Tells the blowers their place in the furnace, which decides how hard they are to turn. */
    private void rankBlowers(List<BlockPos> found) {
        for (BlockPos pos : blowers) {
            if (!found.contains(pos) && level.getBlockEntity(pos) instanceof BlowerBlockEntity blower) {
                blower.setRank(0);
            }
        }
        for (int rank = 0; rank < found.size(); rank++) {
            if (level.getBlockEntity(found.get(rank)) instanceof BlowerBlockEntity blower) {
                blower.setRank(rank);
            }
        }
        blowers = found;
    }

    /** The speed the hottest Blaze Burner straight under the bottom layer gives. */
    private int heatBelow(Direction facing) {
        int percent = 100;
        for (BlockPos pos : kind.layer(worldPosition, facing, 0)) {
            BlockPos below = pos.below();
            if (!level.isLoaded(below)) {
                continue;
            }
            HeatLevel heat = BlazeBurnerBlock.getHeatLevelOf(level.getBlockState(below));
            if (heat.isAtLeast(HeatLevel.SEETHING)) {
                percent = Math.max(percent, AstralLinkConfig.OVEN_SUPERHEATED_SPEED.get());
            } else if (heat.isAtLeast(HeatLevel.FADING)) {
                percent = Math.max(percent, AstralLinkConfig.OVEN_HEATED_SPEED.get());
            }
        }
        return percent;
    }

    /**
     * Whether one layer is in place: bricks everywhere, but a fluid tank where the kind needs one;
     * above and below that tank either will do.
     */
    private boolean isLayer(List<BlockPos> layer, Direction facing, boolean extra) {
        BlockPos tankPos = kind.tank(worldPosition, facing);
        for (BlockPos pos : layer) {
            if (!level.isLoaded(pos)) {
                return false;
            }
            BlockState state = level.getBlockState(pos);
            boolean isTank = FluidTankBlock.isTank(state);
            boolean fits = pos.equals(tankPos) ? isTank
                    : kind.isPart(state) || isTank && kind.mayBeTank(worldPosition, facing, pos);
            if (!fits || extra && !OvenStructures.isFree(level, worldPosition, pos)) {
                return false;
            }
        }
        return true;
    }

    /** Moves the fluid into the fluid tank of the structure. */
    private void pushFluid() {
        for (BlockPos pos : tanks) {
            IFluidHandler target = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
            if (target == null) {
                continue;
            }
            int moved = target.fill(tank.getFluid().copy(), FluidAction.EXECUTE);
            tank.drain(moved, FluidAction.EXECUTE);
            if (tank.isEmpty()) {
                return;
            }
        }
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (level != null && !level.isClientSide && formed) {
            OvenStructures.release(level, worldPosition, bricks);
            bricks.forEach(level::invalidateCapabilities);
            bricks = List.of();
            rankBlowers(List.of());
            tanks = List.of();
            formed = false;
            checked = false;
        }
    }

    @Override
    public void destroy() {
        if (level != null && !level.isClientSide) {
            for (int slot = 0; slot < inputs.getSlots(); slot++) {
                Block.popResource(level, worldPosition, inputs.extractItem(slot, Integer.MAX_VALUE, false));
            }
            Block.popResource(level, worldPosition, output.extractItem(0, Integer.MAX_VALUE, false));
        }
        super.destroy();
    }

    // ---- work

    /**
     * A coke oven's speed comes from the heat below it. A blast furnace's from its blowers: 100 %
     * without one, and every blower adds the configured boost at 256 RPM, less in proportion below.
     */
    private int currentSpeed() {
        if (kind == OvenKind.COKE_OVEN) {
            return heatPercent;
        }
        float share = 0;
        for (BlockPos pos : blowers) {
            if (level.getBlockEntity(pos) instanceof KineticBlockEntity blower) {
                share += Math.min(Math.abs(blower.getSpeed()), FULL_BLAST_RPM) / FULL_BLAST_RPM;
            }
        }
        return 100 + Math.round(share * AstralLinkConfig.BLOWER_MAX_BOOST.get());
    }

    private Status work(int speed) {
        List<ItemStack> stacks = new ArrayList<>(inputs.getSlots());
        boolean empty = true;
        for (int slot = 0; slot < inputs.getSlots(); slot++) {
            stacks.add(inputs.getStackInSlot(slot));
            empty &= inputs.getStackInSlot(slot).isEmpty();
        }
        if (empty) {
            current = null;
            progress = 0;
            return Status.IDLE;
        }
        OvenRecipe.Input input = new OvenRecipe.Input(stacks);
        int[] slots = current == null ? null : current.assign(input);
        if (slots == null) {
            current = null;
            progress = 0;
            for (RecipeHolder<OvenRecipe> holder : level.getRecipeManager().getAllRecipesFor(kind.recipeType())) {
                slots = holder.value().assign(input);
                if (slots != null) {
                    current = holder.value();
                    break;
                }
            }
            if (current == null) {
                return Status.IDLE;
            }
        }
        int batch = batch(current, slots);
        if (batch == 0) {
            return Status.OUTPUT_FULL;
        }
        totalTime = current.time();
        progress += speed / 100f;
        if (progress >= totalTime) {
            for (int slot : slots) {
                inputs.extractItem(slot, batch, false);
            }
            output.insertItem(0, current.result().copyWithCount(current.result().getCount() * batch), false);
            if (!current.fluid().isEmpty()) {
                tank.fill(current.fluid().copyWithAmount(current.fluid().getAmount() * batch), FluidAction.EXECUTE);
            }
            progress = 0;
        }
        return Status.RUNNING;
    }

    /** How many items the next batch holds: as many as the height allows, the inputs hold and the outputs take. */
    private int batch(OvenRecipe recipe, int[] slots) {
        int batch = kind.parallel(height);
        for (int slot : slots) {
            batch = Math.min(batch, inputs.getStackInSlot(slot).getCount());
        }
        ItemStack result = recipe.result();
        ItemStack held = output.getStackInSlot(0);
        if (!held.isEmpty() && !ItemStack.isSameItemSameComponents(held, result)) {
            return 0;
        }
        batch = Math.min(batch, (result.getMaxStackSize() - held.getCount()) / result.getCount());
        FluidStack fluid = recipe.fluid();
        if (!fluid.isEmpty()) {
            if (!tank.isEmpty() && !FluidStack.isSameFluidSameComponents(tank.getFluid(), fluid)) {
                return 0;
            }
            batch = Math.min(batch, (TANK_CAPACITY - tank.getFluidAmount()) / fluid.getAmount());
        }
        return Math.max(batch, 0);
    }

    /** Whether some recipe of this structure uses the item. */
    public boolean isIngredient(ItemStack stack) {
        for (int slot = 0; slot < inputs.getSlots(); slot++) {
            if (acceptsInput(slot, stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Every input slot belongs to one place in the recipes' ingredient lists: the first slot takes
     * what some recipe names first, the second what some recipe names second. This keeps two kinds
     * of iron from filling both slots of a blast furnace and leaving no room for the coke.
     */
    private boolean acceptsInput(int slot, ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        for (RecipeHolder<OvenRecipe> holder : level.getRecipeManager().getAllRecipesFor(kind.recipeType())) {
            List<Ingredient> ingredients = holder.value().ingredients();
            if (slot < ingredients.size() && ingredients.get(slot).test(stack)) {
                return true;
            }
        }
        return false;
    }

    /** Puts a stack from a player's hand into the inputs; returns what did not fit. */
    public ItemStack insert(ItemStack stack) {
        ItemStack rest = stack;
        for (int slot = 0; slot < inputs.getSlots() && !rest.isEmpty(); slot++) {
            rest = automation.insertItem(slot, rest, false);
        }
        return rest;
    }

    /** Takes the product for a player, or, if there is none, the input that was put in last. */
    public ItemStack takeOut() {
        ItemStack taken = output.extractItem(0, Integer.MAX_VALUE, false);
        for (int slot = inputs.getSlots() - 1; slot >= 0 && taken.isEmpty(); slot--) {
            taken = inputs.extractItem(slot, Integer.MAX_VALUE, false);
        }
        return taken;
    }

    private final class Automation implements IItemHandler {
        @Override
        public int getSlots() {
            return inputs.getSlots() + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < inputs.getSlots() ? inputs.getStackInSlot(slot) : output.getStackInSlot(0);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot >= inputs.getSlots() || !acceptsInput(slot, stack)) {
                return stack;
            }
            return inputs.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < inputs.getSlots() ? ItemStack.EMPTY : output.extractItem(0, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < inputs.getSlots() && acceptsInput(slot, stack);
        }
    }

    private final class DrainOnly implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            return tank.getFluid();
        }

        @Override
        public int getTankCapacity(int index) {
            return TANK_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return tank.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return tank.drain(maxDrain, action);
        }
    }

    // ---- data

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Inputs", inputs.serializeNBT(registries));
        tag.put("Output", output.serializeNBT(registries));
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.putFloat("Progress", progress);
        tag.putInt("TotalTime", totalTime);
        if (clientPacket) {
            tag.putBoolean("Formed", formed);
            tag.putInt("Height", height);
            tag.putInt("Speed", speedPercent);
            tag.putInt("Status", status.ordinal());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        CompoundTag inputTag = tag.getCompound("Inputs");
        // The number of slots belongs to the kind of structure, not to the saved data
        inputTag.remove("Size");
        inputs.deserializeNBT(registries, inputTag);
        output.deserializeNBT(registries, tag.getCompound("Output"));
        tank.readFromNBT(registries, tag.getCompound("Tank"));
        progress = tag.getFloat("Progress");
        totalTime = tag.getInt("TotalTime");
        if (clientPacket) {
            formed = tag.getBoolean("Formed");
            height = tag.getInt("Height");
            speedPercent = tag.getInt("Speed");
            status = Status.values()[Math.floorMod(tag.getInt("Status"), Status.values().length)];
        }
    }

    // ---- goggles

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable(LANG + kind.id())));
        switch (status) {
            case INCOMPLETE -> line(tooltip, ChatFormatting.RED, kind.incompleteKey(), kind.minBricks());
            case IDLE -> line(tooltip, ChatFormatting.GRAY, "oven.idle");
            case OUTPUT_FULL -> line(tooltip, ChatFormatting.GOLD, "oven.output_full");
            case RUNNING -> line(tooltip, ChatFormatting.AQUA, "oven.progress",
                    totalTime == 0 ? 0 : Math.min(100, (int) (progress * 100 / totalTime)));
        }
        if (formed && kind.maxHeight() > kind.minHeight()) {
            line(tooltip, ChatFormatting.GRAY, "oven.layers", height, kind.maxHeight(), kind.parallel(height));
        }
        if (formed && kind == OvenKind.COKE_OVEN && speedPercent > 100) {
            line(tooltip, ChatFormatting.GRAY, "oven.heated", speedPercent);
        }
        if (formed && kind == OvenKind.BLAST_FURNACE) {
            line(tooltip, ChatFormatting.GRAY, speedPercent > 100 ? "oven.blast" : "oven.no_blast", speedPercent);
        }
        for (int slot = 0; slot < inputs.getSlots(); slot++) {
            itemLine(tooltip, "oven.input", inputs.getStackInSlot(slot));
        }
        itemLine(tooltip, "oven.output", output.getStackInSlot(0));
        if (!tank.isEmpty()) {
            line(tooltip, ChatFormatting.GRAY, "oven.fluid", tank.getFluid().getHoverName(),
                    tank.getFluidAmount(), TANK_CAPACITY);
        }
        return true;
    }

    private static void itemLine(List<Component> tooltip, String key, ItemStack stack) {
        if (!stack.isEmpty()) {
            line(tooltip, ChatFormatting.GRAY, key, stack.getCount(), stack.getHoverName());
        }
    }

    private static void line(List<Component> tooltip, ChatFormatting color, String key, Object... args) {
        tooltip.add(Component.literal("     ").append(Component.translatable(LANG + key, args).withStyle(color)));
    }
}
