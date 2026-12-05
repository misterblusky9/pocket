package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.fluid.ModFluids;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.createmod.catnip.theme.Color;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Vector3f;

@EventBusSubscriber(modid = PocketSized.MOD_ID, value = Dist.CLIENT)
public final class WarpedBlendClient {
    private static final ResourceLocation STILL =
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "fluid/warped_blend_still");
    private static final ResourceLocation FLOWING =
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "fluid/warped_blend_flow");
    private static final int FOG_COLOR = 0xFF103E44;

    private WarpedBlendClient() {}

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new Extensions(), ModFluids.WARPED_BLEND_TYPE.get());
    }

    private static final class Extensions implements IClientFluidTypeExtensions {
        private final Vector3f fogColor = new Color(FOG_COLOR, false).asVectorF();

        @Override
        public ResourceLocation getStillTexture() {
            return STILL;
        }

        @Override
        public ResourceLocation getFlowingTexture() {
            return FLOWING;
        }

        @Override
        public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level,
                                       int renderDistance, float darkenWorldAmount, Vector3f fluidFogColor) {
            return fogColor;
        }

        @Override
        public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance,
                                    float partialTick, float nearDistance, float farDistance, FogShape shape) {
            float distance = 1.0F / 32.0F * AllConfigs.client().chocolateTransparencyMultiplier.getF();
            if (distance != 1.0F) {
                RenderSystem.setShaderFogShape(FogShape.CYLINDER);
                RenderSystem.setShaderFogStart(-8.0F);
                RenderSystem.setShaderFogEnd(96.0F * distance);
            }
        }
    }
}
