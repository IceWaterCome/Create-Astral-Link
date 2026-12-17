package io.github.icewatercome.astrallink.furnace;

import io.github.icewatercome.astrallink.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A brick of a coke oven or a blast furnace. Its block entity holds nothing and never ticks; it is
 * there because Create's funnels and pipes only connect to blocks that have one. What they reach
 * through it is the inventory of the controller (see {@link OvenStructures}).
 */
public class OvenBrickBlock extends Block implements EntityBlock {
    public OvenBrickBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BlockEntity(ModContent.OVEN_BRICK_BE.get(), pos, state) {};
    }
}
