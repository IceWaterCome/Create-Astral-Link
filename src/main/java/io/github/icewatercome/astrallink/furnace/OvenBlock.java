package io.github.icewatercome.astrallink.furnace;

import com.simibubi.create.foundation.block.IBE;
import io.github.icewatercome.astrallink.CreateAstralLink;
import io.github.icewatercome.astrallink.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * The controller block of a coke oven or a blast furnace. It has no screen: right-click it with
 * an ingredient to put that in, with an empty hand to take the product, with a bucket to take the
 * fluid. {@code FACING} points out of the structure.
 */
public class OvenBlock extends Block implements IBE<OvenBlockEntity> {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final OvenKind kind;

    public OvenBlock(Properties properties, OvenKind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public OvenKind kind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof OvenBlockEntity oven)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean container = stack.getCapability(Capabilities.FluidHandler.ITEM) != null;
        boolean ingredient = oven.isIngredient(stack);
        if (!container && !ingredient) {
            // Bricks and other items keep their own use
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!oven.isFormed()) {
            return tellIncomplete(level, player) ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                    : ItemInteractionResult.FAIL;
        }
        if (container && !ingredient) {
            return FluidUtil.interactWithFluidHandler(player, hand, oven.fluidHandler())
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            player.setItemInHand(hand, oven.insert(stack));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof OvenBlockEntity oven)) {
            return InteractionResult.PASS;
        }
        if (!oven.isFormed()) {
            tellIncomplete(level, player);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            ItemStack taken = oven.takeOut();
            if (!taken.isEmpty() && !player.getInventory().add(taken)) {
                player.drop(taken, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private boolean tellIncomplete(Level level, Player player) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable(
                    CreateAstralLink.MOD_ID + ".goggles." + kind.incompleteKey(), kind.minBricks()), true);
        }
        return true;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        IBE.onRemove(state, level, pos, newState);
    }

    /** Fire in the door and smoke out of the top while it works. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        Direction facing = state.getValue(FACING);
        if (random.nextDouble() < 0.1) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                    SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1, 1, false);
        }
        double across = random.nextDouble() * 0.6 - 0.3;
        double x = pos.getX() + 0.5 + facing.getStepX() * 0.52 + facing.getStepZ() * across;
        double y = pos.getY() + 0.2 + random.nextDouble() * 0.4;
        double z = pos.getZ() + 0.5 + facing.getStepZ() * 0.52 + facing.getStepX() * across;
        level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0, 0);
        level.addParticle(ParticleTypes.FLAME, x, y, z, 0, 0, 0);
        if (random.nextInt(3) == 0) {
            int height = level.getBlockEntity(pos) instanceof OvenBlockEntity oven ? oven.height()
                    : kind.minHeight();
            BlockPos top = kind.top(pos, facing, height);
            level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true,
                    top.getX() + 0.3 + random.nextDouble() * 0.4, top.getY() + 1.05,
                    top.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.07, 0);
        }
    }

    @Override
    public Class<OvenBlockEntity> getBlockEntityClass() {
        return OvenBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends OvenBlockEntity> getBlockEntityType() {
        return ModContent.OVEN_BE.get();
    }
}
