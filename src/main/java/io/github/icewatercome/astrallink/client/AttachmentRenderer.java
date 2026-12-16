package io.github.icewatercome.astrallink.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import io.github.icewatercome.astrallink.oxygen.ChargerBlockEntity;
import io.github.icewatercome.astrallink.oxygen.TankAttachmentBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the turning shaft through a tank attachment and, for the charger, the item in it on the
 * machine's front.
 */
public class AttachmentRenderer<T extends TankAttachmentBlockEntity> extends SafeBlockEntityRenderer<T> {
    public AttachmentRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(T be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
            int overlay) {
        SuperByteBuffer shaft = CachedBuffers.block(KineticBlockEntityRenderer.KINETIC_BLOCK,
                KineticBlockEntityRenderer.shaft(KineticBlockEntityRenderer.getRotationAxisOf(be)));
        KineticBlockEntityRenderer.standardKineticRotationTransform(shaft, be, light)
                .renderInto(ms, buffer.getBuffer(RenderType.solid()));

        if (be instanceof ChargerBlockEntity charger && !charger.heldItem().isEmpty()) {
            ItemStack stack = charger.heldItem();
            ms.pushPose();
            ms.translate(0.5, 0.5, 0.5);
            ms.mulPose(be.facing().getRotation());
            ms.translate(0, 0.53, 0);
            ms.mulPose(Axis.XP.rotationDegrees(-90));
            ms.scale(0.5f, 0.5f, 0.5f);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay,
                    ms, buffer, be.getLevel(), 0);
            ms.popPose();
        }
    }
}
