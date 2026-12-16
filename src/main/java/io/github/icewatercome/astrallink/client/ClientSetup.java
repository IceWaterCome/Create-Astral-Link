package io.github.icewatercome.astrallink.client;

import io.github.icewatercome.astrallink.ModContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only registration: the block entity renderers and the Ponder scenes. */
public final class ClientSetup {
    private ClientSetup() {}

    public static void init(IEventBus modBus) {
        net.createmod.ponder.foundation.PonderIndex.addPlugin(new OxygenPonder());
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModContent.VENTILATOR_BE.get(), AttachmentRenderer::new);
            event.registerBlockEntityRenderer(ModContent.CHARGER_BE.get(), AttachmentRenderer::new);
            event.registerBlockEntityRenderer(ModContent.SEPARATOR_BE.get(), AttachmentRenderer::new);
        });
    }
}
