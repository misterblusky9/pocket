package com.misterblusky9.pym.internal.mixin.entity;

import com.misterblusky9.pym.internal.entity.PlotPathing;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PathNavigation.class)
public abstract class PlotPathFollowMixin {
    @Shadow @Final protected Mob mob;
    @Shadow @Final protected Level level;
    @Shadow @Nullable protected Path path;
    @Shadow protected int tick;
    @Shadow protected int lastStuckCheck;
    @Shadow protected Vec3 lastStuckCheckPos;
    @Shadow protected Vec3i timeoutCachedNode;
    @Shadow protected long timeoutTimer;
    @Shadow protected long lastTimeoutCheck;
    @Shadow protected double timeoutLimit;
    @Shadow protected float maxDistanceToWaypoint;
    @Shadow private boolean isStuck;

    @Shadow protected abstract Vec3 getTempMobPos();

    @Shadow public abstract boolean canCutCorner(PathType pathType);

    @Shadow protected abstract boolean canMoveDirectly(Vec3 from, Vec3 to);

    @Shadow public abstract void stop();

    @Inject(method = "followThePath", at = @At("HEAD"), cancellable = true)
    private void pym$followInPlot(CallbackInfo ci) {
        Path path = this.path;
        if (path == null || path.isDone()) return;
        SubLevel frame = PlotPathing.scaledFrame(this.mob);
        if (frame == null) return;
        Node next = path.getNextNode();
        if (Sable.HELPER.getContaining(this.level, next.asBlockPos()) != frame) return;

        double scale = PlotPathing.scaleOf(frame);
        Pose3d pose = frame.logicalPose();
        Vec3 world = this.getTempMobPos();
        Vec3 local = pose.transformPositionInverse(this.mob.position());
        Vec3 localTemp = (Object) this instanceof GroundPathNavigation
                ? new Vec3(local.x, Mth.floor(local.y + 0.5), local.z)
                : local;

        float width = (float) (this.mob.getBbWidth() / scale);
        float reach = width > 0.75F ? width / 2.0F : 0.75F - width / 2.0F;
        this.maxDistanceToWaypoint = (float) (reach * scale);
        double offset = ((int) (width + 1.0F)) / 2.0;
        double dx = Math.abs(local.x - (next.x + offset));
        double dy = Math.abs(local.y - next.y);
        double dz = Math.abs(local.z - (next.z + offset));
        boolean reached = dx <= reach && dz <= reach && dy < 1.0;
        if (reached || this.canCutCorner(next.type) && this.pym$targetNextInPlot(path, localTemp, world)) {
            path.advance();
        }

        this.pym$stuckInPlot(world, localTemp, scale);
        ci.cancel();
    }

    @Unique
    private boolean pym$targetNextInPlot(Path path, Vec3 localTemp, Vec3 world) {
        int index = path.getNextNodeIndex();
        if (index + 1 >= path.getNodeCount()) return false;
        Vec3 next = Vec3.atBottomCenterOf(path.getNode(index).asBlockPos());
        if (!localTemp.closerThan(next, 2.0)) return false;
        if (this.canMoveDirectly(world, path.getNextEntityPos(this.mob))) return true;
        Vec3 after = Vec3.atBottomCenterOf(path.getNode(index + 1).asBlockPos());
        Vec3 toNext = next.subtract(localTemp);
        Vec3 toAfter = after.subtract(localTemp);
        double nextSq = toNext.lengthSqr();
        double afterSq = toAfter.lengthSqr();
        if (!(afterSq < nextSq) && !(nextSq < 0.5)) return false;
        return toAfter.normalize().dot(toNext.normalize()) < 0.0;
    }

    @Unique
    private void pym$stuckInPlot(Vec3 world, Vec3 localTemp, double scale) {
        if (this.tick - this.lastStuckCheck > 100) {
            float speed = this.mob.getSpeed();
            float factor = speed >= 1.0F ? speed : speed * speed;
            float limit = factor * 100.0F * 0.25F;
            if (world.distanceToSqr(this.lastStuckCheckPos) < (double) (limit * limit)) {
                this.isStuck = true;
                this.stop();
            } else {
                this.isStuck = false;
            }
            this.lastStuckCheck = this.tick;
            this.lastStuckCheckPos = world;
        }

        Path path = this.path;
        if (path == null || path.isDone()) return;
        BlockPos node = path.getNextNode().asBlockPos();
        long time = this.level.getGameTime();
        if (node.equals(this.timeoutCachedNode)) {
            this.timeoutTimer += time - this.lastTimeoutCheck;
        } else {
            this.timeoutCachedNode = node;
            double distance = localTemp.distanceTo(Vec3.atBottomCenterOf(node)) * scale;
            float speed = this.mob.getSpeed();
            this.timeoutLimit = speed > 0.0F ? distance / (double) speed * 20.0 : 0.0;
        }

        if (this.timeoutLimit > 0.0 && (double) this.timeoutTimer > this.timeoutLimit * 3.0) {
            this.timeoutCachedNode = Vec3i.ZERO;
            this.timeoutTimer = 0L;
            this.timeoutLimit = 0.0;
            this.isStuck = false;
            this.stop();
        }
        this.lastTimeoutCheck = time;
    }
}
