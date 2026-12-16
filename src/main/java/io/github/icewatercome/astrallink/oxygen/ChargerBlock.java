package io.github.icewatercome.astrallink.oxygen;

import io.github.icewatercome.astrallink.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The oxygen charger: right-click puts an oxygen container into it or takes it back. */
public class ChargerBlock extends TankAttachmentBlock<ChargerBlockEntity> {
    public ChargerBlock(Properties properties) {
        super(properties, ChargerBlockEntity.class, () -> ModContent.CHARGER_BE.get());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ChargerBlockEntity charger)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean holdsContainer = !stack.isEmpty() && OxygenFluids.isContainer(stack);
        if (!holdsContainer && (!stack.isEmpty() || charger.heldItem().isEmpty())) {
            // Wrenches and other items keep their own use
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            ItemStack taken = charger.swapHeldItem(holdsContainer ? stack.split(1) : ItemStack.EMPTY);
            if (!taken.isEmpty() && !player.getInventory().add(taken)) {
                player.drop(taken, false);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
