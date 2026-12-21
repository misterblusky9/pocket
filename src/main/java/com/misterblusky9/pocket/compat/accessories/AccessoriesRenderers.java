package com.misterblusky9.pocket.compat.accessories;

import com.misterblusky9.pocket.compat.CompressorBeltRender;
import com.misterblusky9.pocket.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.client.DefaultAccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotReference;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

public final class AccessoriesRenderers {
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            AccessoriesRendererRegistry.registerRenderer(ModItems.SELF_RESIZE_DEVICE.get(), Compressor::new);
            AccessoriesRendererRegistry.registerRenderer(ModItems.CREATIVE_PSC.get(), Compressor::new);
        });
    }

    private static final class Compressor implements AccessoryRenderer {
        @Override
        public <M extends LivingEntity> void render(
                ItemStack stack, SlotReference reference, PoseStack pose, EntityModel<M> model,
                MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
                float partialTicks, float ageInTicks, float netHeadYaw, float headPitch
        ) {
            if (model instanceof HumanoidModel<?> humanoid) {
                CompressorBeltRender.render(stack, reference.entity(), humanoid, pose, buffers, light);
            }
        }
    }

    private AccessoriesRenderers() {}
}
