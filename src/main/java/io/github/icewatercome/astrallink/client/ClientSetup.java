package io.github.icewatercome.astrallink.client;

import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import io.github.icewatercome.astrallink.ModContent;
import io.github.icewatercome.astrallink.furnace.OvenKind;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;

/** Client-only registration: the block entity renderers, the look of creosote, connected textures and the Ponder scenes. */
public final class ClientSetup {
    private ClientSetup() {}

    public static void init(IEventBus modBus) {
        net.createmod.ponder.foundation.PonderIndex.addPlugin(new OxygenPonder());
        // The bucket model takes its fluid's colour from this handler
        modBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(
                new DynamicFluidContainerModel.Colors(), ModContent.CREOSOTE_BUCKET.get()));
        connect(OvenKind.COKE_OVEN, ModContent.COKE_OVEN_BRICKS.getId(), ModContent.COKE_OVEN.getId());
        connect(OvenKind.BLAST_FURNACE, ModContent.BLAST_BRICKS.getId(), ModContent.BLAST_FURNACE.getId(),
                ModContent.BLOWER.getId());
        modBus.addListener((RegisterClientExtensionsEvent event) -> event.registerFluidType(
                new IClientFluidTypeExtensions() {
                    // Vanilla's grey water textures, tinted dark brown
                    @Override
                    public ResourceLocation getStillTexture() {
                        return ResourceLocation.withDefaultNamespace("block/water_still");
                    }

                    @Override
                    public ResourceLocation getFlowingTexture() {
                        return ResourceLocation.withDefaultNamespace("block/water_flow");
                    }

                    @Override
                    public int getTintColor() {
                        return 0xF0403014;
                    }
                }, ModContent.CREOSOTE_TYPE.get()));
        modBus.addListener((FMLClientSetupEvent event) -> {
            ItemBlockRenderTypes.setRenderLayer(ModContent.CREOSOTE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModContent.FLOWING_CREOSOTE.get(), RenderType.translucent());
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModContent.VENTILATOR_BE.get(), AttachmentRenderer::new);
            event.registerBlockEntityRenderer(ModContent.CHARGER_BE.get(), AttachmentRenderer::new);
            event.registerBlockEntityRenderer(ModContent.SEPARATOR_BE.get(), AttachmentRenderer::new);
            event.registerBlockEntityRenderer(ModContent.BLOWER_BE.get(), BlowerRenderer::new);
        });
    }

    /**
     * Gives blocks Create's connected textures: wherever their models use the kind's brick texture,
     * the tile from its {@code <bricks>_connected} sheet that fits the neighbours is drawn instead.
     */
    private static void connect(OvenKind kind, ResourceLocation bricks, ResourceLocation... others) {
        CTSpriteShiftEntry shift = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                bricks.withPrefix("block/"), bricks.withPath(path -> "block/" + path + "_connected"));
        OvenCTBehaviour behaviour = new OvenCTBehaviour(shift, kind);
        CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(bricks, model -> new CTModel(model, behaviour));
        for (ResourceLocation other : others) {
            CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(other, model -> new CTModel(model, behaviour));
        }
    }
}
