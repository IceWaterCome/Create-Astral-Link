package io.github.icewatercome.astrallink.furnace;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import io.github.icewatercome.astrallink.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The blast furnace blower: takes the place of a brick in the furnace's wall and is driven by a
 * shaft on the side that faces out ({@code FACING}). The furnace works faster the faster it turns
 * (see {@link OvenBlockEntity}). A furnace uses up to three of them; each one more is twice as
 * hard to turn (see {@link BlowerBlockEntity}).
 */
public class BlowerBlock extends DirectionalKineticBlock implements IBE<BlowerBlockEntity> {
    public BlowerBlock(Properties properties) {
        super(properties);
    }

    /** The shaft side looks at the player, so that it ends up on the outside of the wall. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<BlowerBlockEntity> getBlockEntityClass() {
        return BlowerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends BlowerBlockEntity> getBlockEntityType() {
        return ModContent.BLOWER_BE.get();
    }
}
