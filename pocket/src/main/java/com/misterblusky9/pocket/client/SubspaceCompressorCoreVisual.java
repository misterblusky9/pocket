package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.block.SubspaceCompressorCoreBlockEntity;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.core.Direction;

import java.util.function.Consumer;

public final class SubspaceCompressorCoreVisual extends SingleAxisRotatingVisual<SubspaceCompressorCoreBlockEntity>
        implements SimpleDynamicVisual {
    private final TransformedInstance gear;
    private int packedLight;

    public SubspaceCompressorCoreVisual(
            VisualizationContext context,
            SubspaceCompressorCoreBlockEntity blockEntity,
            float partialTick
    ) {
        super(context, blockEntity, partialTick, Models.partial(AllPartialModels.SHAFT));
        this.gear = instancerProvider()
                .instancer(InstanceTypes.TRANSFORMED,
                        Models.partial(SubspaceCompressorCoreRenderer.gear(this.blockState)))
                .createInstance();
        this.packedLight = computePackedLight();
        spinGear(partialTick);
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        spinGear(context.partialTick());
    }

    private void spinGear(float partialTick) {
        CompressionCogSpin spin = SubspaceCompressorCoreGear.spin(this.blockEntity, partialTick);
        Direction facing = this.blockEntity.facing();
        this.gear.setIdentityTransform()
                .translate(getVisualPosition())
                .center()
                .rotate(AngleHelper.rad(spin.angle), Direction.get(Direction.AxisDirection.POSITIVE, facing.getAxis()))
                .rotate(SubspaceCompressorCoreGear.facing(facing))
                .uncenter();
        this.gear.light(spin.glowingLight(this.packedLight));
        this.gear.setChanged();
    }

    @Override
    public void updateLight(float partialTick) {
        super.updateLight(partialTick);
        this.packedLight = computePackedLight();
    }

    @Override
    protected void _delete() {
        super._delete();
        this.gear.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        super.collectCrumblingInstances(consumer);
        consumer.accept(this.gear);
    }
}
