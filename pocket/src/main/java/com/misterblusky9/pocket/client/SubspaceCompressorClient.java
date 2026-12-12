package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlock;
import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlockEntity;
import com.misterblusky9.pocket.block.SubspaceCompressorCoreBlockEntity;
import com.misterblusky9.pocket.compression.CannonArc;
import com.misterblusky9.pocket.config.DeviceRanges;
import com.misterblusky9.pocket.compression.EntityCompressionTargeting;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SubspaceCompressorClient {
    private static final float CANNON_BEAM_WIDTH = 4.0F;
    private static final Map<UUID, CannonOwner> FIRING = new ConcurrentHashMap<>();

    private SubspaceCompressorClient() {}

    public static void tick(SubspaceCompressorCoreBlockEntity compressor) {
        ShrinkpadField.tick(compressor, compressor.getLevel(), compressor.fedPeripheral(), compressor.beamGrowing());
        com.misterblusky9.pocket.client.sound.CompressionGunSounds.compressor(compressor);
    }

    public static void cannon(MountedCompressionCannonBaseBlockEntity base) {
        Level level = base.getLevel();
        if (!(level instanceof ClientLevel)) return;
        BlockPos pos = base.getBlockPos();
        UUID id = MountedCompressionCannonBaseBlock.sourceId(level, pos);
        CannonOwner owner = FIRING.get(id);
        com.misterblusky9.pocket.client.sound.CompressionGunSounds.cannon(base, id);
        if (!base.isFiring() || MountedCompressionCannonBaseBlock.muzzle(level, pos) == null) {
            if (owner != null && owner.anchor == base) stop(id);
            return;
        }
        if (owner == null || owner.anchor != base) FIRING.put(id, new CannonOwner(base, level, pos.immutable()));
        CompressionBeamRenderer.setFiring(id, true, base.isGrowing());
    }

    public static void removed(SubspaceCompressorCoreBlockEntity compressor) {
        ShrinkpadField.removed(compressor);
    }

    private static void stop(UUID id) {
        FIRING.remove(id);
        CompressionBeamRenderer.setFiring(id, false, false);
    }

    static @Nullable CompressionBeamOwner owner(UUID id) {
        CannonOwner owner = FIRING.get(id);
        if (owner == null) return null;
        if (owner.anchor.isRemoved() || owner.muzzlePos() == null) {
            stop(id);
            return null;
        }
        return owner;
    }

    static class CannonOwner implements CompressionBeamOwner {
        private final MountedCompressionCannonBaseBlockEntity anchor;
        private final Level level;
        private final BlockPos pos;

        CannonOwner(MountedCompressionCannonBaseBlockEntity anchor, Level level, BlockPos pos) {
            this.anchor = anchor;
            this.level = level;
            this.pos = pos;
        }

        private Direction facing() {
            BlockState state = this.level.getBlockState(this.pos);
            return state.getBlock() instanceof MountedCompressionCannonBaseBlock
                    ? state.getValue(MountedCompressionCannonBaseBlock.FACING)
                    : Direction.NORTH;
        }

        private @Nullable BlockPos muzzlePos() {
            return MountedCompressionCannonBaseBlock.muzzle(this.level, this.pos);
        }

        private BlockPos frontPos() {
            BlockPos muzzle = muzzlePos();
            return muzzle == null ? this.pos : muzzle;
        }

        @Override
        public @Nullable ClientSubLevel hostSubLevel() {
            SubLevel host = Sable.HELPER.getContaining(this.level, this.pos);
            return host instanceof ClientSubLevel subLevel && !subLevel.isRemoved() ? subLevel : null;
        }

        private Vec3 toWorld(Vec3 frame, float partialTick) {
            ClientSubLevel subLevel = hostSubLevel();
            if (subLevel == null) return frame;
            Vector3d world = subLevel.renderPose(partialTick).transformPosition(new Vector3d(frame.x, frame.y, frame.z));
            return new Vec3(world.x, world.y, world.z);
        }

        @Override
        public MuzzleFlash.@Nullable Placement flash(float partialTick) {
            BlockPos nose = muzzlePos();
            if (nose == null) return null;
            double turn = Math.toRadians((facing().toYRot() + 180.0F) % 360.0F);
            Vec3 right = new Vec3(Math.cos(turn), 0.0D, Math.sin(turn));
            Vec3 back = new Vec3(-Math.sin(turn), 0.0D, Math.cos(turn));
            Vec3 centre = Vec3.atCenterOf(nose);
            Vec3 origin = toWorld(centre, partialTick);
            return new MuzzleFlash.Placement(MuzzleFlash.CANNON, origin,
                    toWorld(centre.add(right), partialTick).subtract(origin),
                    toWorld(centre.add(0.0D, 1.0D, 0.0D), partialTick).subtract(origin),
                    toWorld(centre.add(back), partialTick).subtract(origin));
        }

        @Override
        public Vec3 muzzle(float partialTick) {
            Vec3 normal = Vec3.atLowerCornerOf(facing().getNormal());
            return toWorld(Vec3.atCenterOf(frontPos()).add(normal.scale(0.5D)), partialTick);
        }

        @Override
        public Vec3 aimOrigin() {
            return muzzle(1.0F);
        }

        @Override
        public Vec3 aimDirection() {
            Vec3 centre = Vec3.atCenterOf(this.pos);
            Vec3 direction = toWorld(centre.add(Vec3.atLowerCornerOf(facing().getNormal())), 1.0F)
                    .subtract(toWorld(centre, 1.0F));
            return direction.lengthSqr() < 1.0E-9D ? new Vec3(0.0D, 0.0D, -1.0D) : direction.normalize();
        }

        @Override
        public double range() {
            return (DeviceRanges.mountedCannonRange() + 1.0D) * Pym.scale().at(this.level, this.pos);
        }

        @Override
        public double scale() {
            double scale = Pym.scale().at(this.level, this.pos);
            return ScaleBounds.isValid(scale) ? scale : ScaleBounds.FULL;
        }

        @Override
        public double gravity() {
            return CannonArc.worldGravity(scale());
        }

        @Override
        public float beamWidth() {
            return CANNON_BEAM_WIDTH;
        }

        @Override
        public @Nullable Entity emitter() {
            return null;
        }

        @Override
        public boolean precharged() {
            return true;
        }

        @Override
        public EntityCompressionTargeting.@Nullable Target entityTarget(double range) {
            return EntityCompressionTargeting.findAlong(this.level, aimOrigin(), aimDirection(), range, null, false);
        }
    }
}
