package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.block.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class ShrinkrayEncasingClient {
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.SHRINKRAY_ENCASED_SHAFT.get(), ShaftRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SHRINKRAY_ENCASED_COGWHEEL.get(), EncasedCogRenderer::small);
        event.registerBlockEntityRenderer(ModBlockEntities.SHRINKRAY_ENCASED_LARGE_COGWHEEL.get(), EncasedCogRenderer::large);
    }

    public static void registerVisuals(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            SimpleBlockEntityVisualizer.builder(ModBlockEntities.SHRINKRAY_ENCASED_SHAFT.get())
                    .factory(SingleAxisRotatingVisual::shaft)
                    .skipVanillaRender(be -> true)
                    .apply();
            SimpleBlockEntityVisualizer.builder(ModBlockEntities.SHRINKRAY_ENCASED_COGWHEEL.get())
                    .factory(EncasedCogVisual::small)
                    .skipVanillaRender(be -> true)
                    .apply();
            SimpleBlockEntityVisualizer.builder(ModBlockEntities.SHRINKRAY_ENCASED_LARGE_COGWHEEL.get())
                    .factory(EncasedCogVisual::large)
                    .skipVanillaRender(be -> true)
                    .apply();
        });
    }

    private ShrinkrayEncasingClient() {}
}
