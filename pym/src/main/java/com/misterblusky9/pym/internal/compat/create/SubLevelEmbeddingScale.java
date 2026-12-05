package com.misterblusky9.pym.internal.compat.create;

import com.misterblusky9.pym.api.ScaleBounds;
import dev.engine_room.flywheel.api.visualization.VisualEmbedding;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.core.Vec3i;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class SubLevelEmbeddingScale {
    private SubLevelEmbeddingScale() {
    }

    public static void apply(ClientSubLevel subLevel, VisualEmbedding embedding, Vec3i parentOrigin) {
        Pose3dc renderPose = subLevel.renderPose();
        Vector3dc scale = renderPose.scale();
        if (Math.abs(scale.x() - 1.0D) <= ScaleBounds.EPSILON
                && Math.abs(scale.y() - 1.0D) <= ScaleBounds.EPSILON
                && Math.abs(scale.z() - 1.0D) <= ScaleBounds.EPSILON) return;

        Vec3i localOrigin = embedding.renderOrigin();
        Vector3dc position = renderPose.position();
        Vector3d translation = renderPose.rotationPoint().sub(
                localOrigin.getX(), localOrigin.getY(), localOrigin.getZ(), new Vector3d());

        translation.mul(-scale.x(), -scale.y(), -scale.z());
        renderPose.orientation().transform(translation);
        translation.add(
                position.x() - parentOrigin.getX(),
                position.y() - parentOrigin.getY(),
                position.z() - parentOrigin.getZ());

        Matrix4f transform = new Matrix4f()
                .rotation(new Quaternionf(renderPose.orientation()))
                .scale((float) scale.x(), (float) scale.y(), (float) scale.z())
                .setTranslation((float) translation.x, (float) translation.y, (float) translation.z);

        Matrix3f normal = transform.normal(new Matrix3f());
        embedding.transforms(transform, normal);
    }
}
