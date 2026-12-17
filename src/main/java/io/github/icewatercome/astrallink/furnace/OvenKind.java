package io.github.icewatercome.astrallink.furnace;

import io.github.icewatercome.astrallink.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The two brick multiblocks. Each is a solid 3x3 column of its bricks, {@code minHeight} to
 * {@code maxHeight} layers tall, with the controller in the middle of one side of the layer
 * {@code controllerLayer} (counted from the bottom, starting at 0). A coke oven also has a Create
 * fluid tank in its wall, in the middle of the side opposite the controller.
 */
public enum OvenKind {
    /** 3x3x3 to 3x3x6, controller in the second layer, a fluid tank behind it; one input, makes creosote. */
    COKE_OVEN("coke_oven", 3, 6, 1, 1),
    /** 3x3x4, controller in the bottom layer; two inputs; blowers may take the place of bricks. */
    BLAST_FURNACE("blast_furnace", 4, 4, 0, 2);

    private final String id;
    private final int minHeight;
    private final int maxHeight;
    private final int controllerLayer;
    private final int inputSlots;

    OvenKind(String id, int minHeight, int maxHeight, int controllerLayer, int inputSlots) {
        this.id = id;
        this.minHeight = minHeight;
        this.maxHeight = maxHeight;
        this.controllerLayer = controllerLayer;
        this.inputSlots = inputSlots;
    }

    /** The name of the controller block, the recipe type and the lang keys. */
    public String id() {
        return id;
    }

    public int minHeight() {
        return minHeight;
    }

    public int maxHeight() {
        return maxHeight;
    }

    public int inputSlots() {
        return inputSlots;
    }

    /** Bricks of the smallest structure, for the "incomplete" message. */
    public int minBricks() {
        return 9 * minHeight - 1 - (hasTank() ? 1 : 0);
    }

    /** Whether the structure needs a fluid tank in its back wall. */
    public boolean hasTank() {
        return this == COKE_OVEN;
    }

    /** The lang key (after the goggles prefix) of the message for an incomplete structure. */
    public String incompleteKey() {
        return hasTank() ? "oven.incomplete_tank" : "oven.incomplete";
    }

    /**
     * Where the fluid tank has to be: in the controller's layer, in the middle of the opposite side.
     * Null for a structure without one.
     */
    @Nullable
    public BlockPos tank(BlockPos controller, Direction facing) {
        return hasTank() ? controller.relative(facing.getOpposite(), 2) : null;
    }

    /**
     * Whether a fluid tank may stand at this place of the structure: at the tank's place and in the
     * column above and below it, so that the tank can be built taller.
     */
    public boolean mayBeTank(BlockPos controller, Direction facing, BlockPos pos) {
        BlockPos tank = tank(controller, facing);
        return tank != null && tank.getX() == pos.getX() && tank.getZ() == pos.getZ();
    }

    /** Items worked on at the same time: one, and one more for every layer above the smallest size. */
    public int parallel(int height) {
        return Math.max(1, height - minHeight + 1);
    }

    /** Whether the block may stand where the structure needs a brick. */
    public boolean isPart(BlockState state) {
        return this == COKE_OVEN ? state.is(ModContent.COKE_OVEN_BRICKS.get())
                : state.is(ModContent.BLAST_BRICKS.get()) || state.is(ModContent.BLOWER.get());
    }

    /** Whether the block belongs to this kind of structure at all (for connected textures). */
    public boolean isFamily(BlockState state) {
        return isPart(state) || state.getBlock() instanceof OvenBlock oven && oven.kind() == this;
    }

    public RecipeType<OvenRecipe> recipeType() {
        return (this == COKE_OVEN ? ModContent.COKE_OVEN_RECIPE : ModContent.BLAST_FURNACE_RECIPE).get();
    }

    public RecipeSerializer<OvenRecipe> serializer() {
        return (this == COKE_OVEN ? ModContent.COKE_OVEN_SERIALIZER : ModContent.BLAST_FURNACE_SERIALIZER).get();
    }

    /** The middle of the top layer of a structure of this height, where the smoke comes out. */
    public BlockPos top(BlockPos controller, Direction facing, int height) {
        return controller.relative(facing.getOpposite()).above(height - 1 - controllerLayer);
    }

    /** Where the bricks of one layer (0 = bottom) have to be, for a controller at this place. */
    public List<BlockPos> layer(BlockPos controller, Direction facing, int layer) {
        BlockPos center = controller.relative(facing.getOpposite()).above(layer - controllerLayer);
        List<BlockPos> positions = new ArrayList<>(9);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos pos = center.offset(x, 0, z);
                if (!pos.equals(controller)) {
                    positions.add(pos);
                }
            }
        }
        return positions;
    }
}
