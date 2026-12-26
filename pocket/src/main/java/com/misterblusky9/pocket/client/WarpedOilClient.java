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
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Vector3f;

@EventBusSubscriber(modid = PocketSized.MOD_ID, value = Dist.CLIENT)
public final class WarpedOilClient {
    private static final ResourceLocation STILL =
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "fluid/warped_oil_still");
    private static final ResourceLocation FLOWING =
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "fluid/warped_oil_flow");
    private static final ResourceLocation OVERLAY =
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "fluid/warped_oil_overlay");
    private static final int FOG_COLOR = 0xFF103E44;

    private WarpedOilClient() {}

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new Extensions(), ModFluids.WARPED_OIL_TYPE.get());
    }

    @SubscribeEvent
    @SuppressWarnings("deprecation")
    public static void drawTranslucent(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModFluids.WARPED_OIL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_WARPED_OIL.get(), RenderType.translucent());
        });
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
        public ResourceLocation getOverlayTexture() {
            return OVERLAY;
        }

        @Override
        public int getTintColor(FluidState state, BlockAndTintGetter level, BlockPos pos) {
            return WarpedOilTint.at(pos);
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
