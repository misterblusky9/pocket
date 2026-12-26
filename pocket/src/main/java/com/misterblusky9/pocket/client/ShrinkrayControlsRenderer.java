package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.block.ModBlockEntities;
import com.misterblusky9.pocket.block.ModBlocks;
import com.misterblusky9.pocket.block.ShrinkrayControlsBlock;
import com.misterblusky9.pocket.block.ShrinkrayControlsBlockEntity;
import com.misterblusky9.pocket.network.ShrinkRayBeamColourPayload;
import com.misterblusky9.pym.api.ScaleBounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.simibubi.create.foundation.utility.DyeHelper;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.theme.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class ShrinkrayControlsRenderer extends SmartBlockEntityRenderer<ShrinkrayControlsBlockEntity> {
    static final PartialModel BUTTON = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/shrinkray_controls/button"));
    static final PartialModel PEARLESCENT_BUTTON = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/pearlescent_shrinkray_controls/button"));

    public ShrinkrayControlsRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    public static void init() {}

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.SHRINKRAY_CONTROLS.get(), ShrinkrayControlsRenderer::new);
    }

    @Override
    protected void renderSafe(
            ShrinkrayControlsBlockEntity be, float pt, PoseStack ms, MultiBufferSource buffer, int light, int overlay
    ) {
        BlockState state = be.getBlockState();
        Direction facing = state.getValue(ShrinkrayControlsBlock.FACING);
        Direction model = facing.getOpposite();
        float press = be.button.getValue(pt);

        Vec3 axis = VecHelper.rotate(new Vec3(0, 1, -.325), AngleHelper.horizontalAngle(model), Direction.Axis.Y);
        Vec3 movement = axis.scale(-1 / 24f * press);

        ms.pushPose();
        ms.translate(movement.x, movement.y, movement.z);
        super.renderSafe(be, pt, ms, buffer, light, overlay);
        PartialModel button = state.is(ModBlocks.PEARLESCENT_SHRINKRAY_CONTROLS.get()) ? PEARLESCENT_BUTTON : BUTTON;
        CachedBuffers.partialFacing(button, state, model)
                .light(light)
                .renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
        ms.popPose();

        if (be.linked()) renderLabel(be, facing, -1 / 24f * press, ms, buffer);
    }

    private static void renderLabel(
            ShrinkrayControlsBlockEntity be, Direction facing, float depth, PoseStack ms, MultiBufferSource buffer
    ) {
        String text = HudScaleText.compact(be.selected());
        if (text.isBlank()) return;

        double selected = be.selected();
        double confirmed = be.confirmed();
        int bright;
        int dark;
        if (ScaleBounds.same(selected, confirmed)) {
            Couple<Integer> colours = DyeHelper.getDyeColors(DyeColor.WHITE);
            bright = colours.getFirst();
            dark = colours.getSecond();
        } else {
            bright = selected > confirmed
                    ? ShrinkRayBeamColourPayload.GROW_COLOUR
                    : ShrinkRayBeamColourPayload.SHRINK_COLOUR;
            dark = Color.mixColors(bright, 0, .5f);
        }
        float flicker = be.getLevel() == null ? 0 : be.getLevel().random.nextFloat();
        int flickering = Color.mixColors(bright, dark, flicker / 4);
        Font font = Minecraft.getInstance().font;

        ms.pushPose();
        TransformStack.of(ms)
                .rotateCentered(AngleHelper.rad(AngleHelper.horizontalAngle(facing)), Direction.UP);
        ms.translate(0.275f + 0.125f, 1 + 2 / 16f, 0.5f);
        TransformStack.of(ms).rotate(AngleHelper.rad(67.5f), Direction.WEST);

        int actualWidth = font.width(text);
        int width = Math.max(actualWidth, 12);
        float scale = 1 / (5f * (width - .5f));
        float heightCentering = (width - 8f) / 2;

        ms.translate(0, .15f, depth - .25f);
        ms.scale(scale, -scale, scale);
        ms.translate((float) Math.max(0, width - actualWidth) / 2, heightCentering, 0);
        NixieTubeRenderer.drawInWorldString(ms, buffer, text, flickering);
        ms.translate(.5f, .5f, -1 / 16f);
        NixieTubeRenderer.drawInWorldString(ms, buffer, text, Color.mixColors(dark, 0, .35f));
        ms.popPose();
    }
}
