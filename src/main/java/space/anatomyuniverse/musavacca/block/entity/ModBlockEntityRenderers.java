package space.anatomyuniverse.musavacca.block.entity;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import space.anatomyuniverse.musavacca.block.entity.renderer.PearlCampfireRenderer;
import space.anatomyuniverse.musavacca.block.entity.renderer.VocoTableRenderer;

public final class ModBlockEntityRenderers {
    private ModBlockEntityRenderers() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(ModBlockEntityRenderers::registerRenderers);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.VOCO_TABLE_BLOCK_ENTITY.get(), VocoTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PEARL_CAMPFIRE_BLOCK_ENTITY.get(), PearlCampfireRenderer::new);
    }
}
