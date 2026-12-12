package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import com.misterblusky9.pocket.compression.CannonArc;
import com.misterblusky9.pocket.compression.EntityCompressionTargeting;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.createmod.catnip.outliner.LineOutline;
import net.createmod.catnip.render.DefaultSuperRenderTypeBuffer;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.SubLevelShape;
import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pym.api.client.LineEmitter;
import com.misterblusky9.pym.api.client.ParticleScale;
import org.joml.Vector3d;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3dc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = PocketSized.MOD_ID, value = Dist.CLIENT)
public final class CompressionBeamRenderer {
    public static final int SHRINK_COLOUR = 0x9AF0FF;
    public static final int GROW_COLOUR = 0xFFD24A;
    private static final float LINE_WIDTH = 0.0375F;

    private static final Vec3 BARREL_OFFSET = new Vec3(0.75D, -0.15D, 1.5D);

    private static final double RANGE = 160.0D;
    private static final double MISS_REACH_FRACTION = 0.35D;

    private static final float CHARGE_TICKS =
            com.misterblusky9.pocket.item.CompressionGunItem.CHARGE_TICKS;

    private static final double TRAVEL_SPEED = 6.5D;
    private static final int AIM_DELAY_TICKS = 1;
    private static final int RELEASE_TICKS = 4;
    private static final float GLOW_IN_TICKS = 2.0F;
    public static final int SURGE_TRAVEL_TICKS = CompressionConduitMaterial.OUTBOUND_TICKS;
    private static final float SURGE_WIDTH = 0.28F;
    private static final float SURGE_SWELL = 2.6F;
    private static final float WIDTH_AT_MUZZLE = 1.35F;
    private static final float WIDTH_AT_TIP = 0.55F;

    private static final int IMPACT_PARTICLES_PER_TICK = 1;
    private static final int IMPACT_PARTICLES_SURGE = 3;
    private static final double IMPACT_SPEED = 0.06D;
    private static final double IMPACT_SPREAD = 0.09D;

    private static final double SEGMENT_SPACING = 1.1D;
    private static final double NODE_RADIUS_BASE = 0.055D;
    private static final double SURGE_WOBBLE = 0.10D;
    private static final double JITTER_AMPLITUDE = 0.0009D;
    private static final double JITTER_WAVELENGTH = 2.5D;
    private static final double JITTER_RATE = 0.7D;
    private static final float SURGE_DECAY = 0.86F;
    private static final double PHASE_STEP = 0.017D;
    private static final double SEALED_JITTER = 0.6D;
    private static final double MAX_TRAVEL_TICKS = 10.0D;
    private static final double MIN_TRAVEL_TICKS = 3.0D;
    private static final double MIN_CARRY_REACH = 0.01D;
    private static final int MIN_SEGMENTS = 3;
    private static final int MAX_SEGMENTS = 63;
    private static final float MIN_COLLAPSE = 0.001F;
    private static final double CONDUIT_RADIUS = 0.045D;
    private static final double CONDUIT_TEXTURE_SCALE = 1.25D;

    private static final Map<UUID, Beam> ACTIVE = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();

    private CompressionBeamRenderer() {}

    public static void setFiring(UUID playerId, boolean firing, boolean growing) {
        if (playerId == null) return;
        if (!firing) {
            Beam beam = ACTIVE.get(playerId);
            if (beam != null) beam.stop();
            return;
        }
        ACTIVE.compute(playerId, (id, existing) -> {
            Beam beam = existing == null || !existing.firing ? new Beam(id) : existing;
            beam.growing = growing;
            return beam;
        });
    }

    private static void recoil(UUID playerId) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !playerId.equals(player.getUUID())) return;
        CompressionGunRenderHandler.INSTANCE.shoot(player.getUsedItemHand(), player.position());
    }

    public static float chargeTicks(UUID playerId) {
        Beam beam = playerId == null ? null : ACTIVE.get(playerId);
        return beam == null || !beam.firing ? -1.0F : beam.chargeTicks;
    }

    public static void setTarget(UUID playerId, UUID subLevelId) {
        if (playerId == null) return;
        Beam beam = ACTIVE.get(playerId);
        if (beam != null && beam.firing) beam.lockedTarget = subLevelId;
    }

    public static Vec3 landingOn(UUID playerId, UUID subLevelId) {
        if (playerId == null || subLevelId == null) return null;
        Beam beam = ACTIVE.get(playerId);
        if (beam == null || !subLevelId.equals(beam.lockedTarget) || !beam.targetSurface) return null;
        return beam.endpoint;
    }

    public static boolean hasLockedTarget(UUID subLevelId) {
        if (subLevelId == null) return false;
        for (Beam beam : ACTIVE.values()) {
            if (subLevelId.equals(beam.lockedTarget)) return true;
        }
        return false;
    }

    public static boolean isAimingAt(UUID subLevelId) {
        if (subLevelId == null) return false;
        for (Beam beam : ACTIVE.values()) {
            if (subLevelId.equals(beam.lockedTarget) && beam.targetSurface) return true;
        }
        return false;
    }

    public static void clearTarget(UUID subLevelId) {
        if (subLevelId == null) return;
        for (Beam beam : ACTIVE.values()) {
            if (subLevelId.equals(beam.lockedTarget)) beam.lockedTarget = null;
        }
    }

    static float muzzleGlow(UUID playerId, float partialTick) {
        Beam beam = playerId == null ? null : ACTIVE.get(playerId);
        return beam == null ? 0 : beam.muzzleGlow(partialTick);
    }

    public static boolean surge(UUID playerId, UUID subLevelId) {
        Beam beam = ACTIVE.get(playerId);
        if (beam == null || !beam.canCarry()) return false;

        beam.beginSurge(subLevelId);
        return true;
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) clear();
    }

    public static void clear() {
        ACTIVE.clear();
        CompressionGunMuzzleTracker.clear();
    }

    static Detached detached(UUID id, boolean growing) {
        return new Detached(id, growing);
    }

    public static void tick() {
        if (ACTIVE.isEmpty()) return;

        Level level = Minecraft.getInstance().level;
        if (level == null) {
            ACTIVE.clear();
            return;
        }

        for (Map.Entry<UUID, Beam> entry : ACTIVE.entrySet()) {
            Beam beam = entry.getValue();
            if (beam.tick(ownerOf(level, entry.getKey()), level)) {
                ACTIVE.remove(entry.getKey(), beam);
                CompressionGunMuzzleTracker.clear(entry.getKey());
            }
        }
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        CompressionGunMuzzleTracker.worldProjection(event.getProjectionMatrix());
        if (ACTIVE.isEmpty()) return;

        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        if (level == null) return;

        float partialTick = minecraft.getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poses = event.getPoseStack();
        SuperRenderTypeBuffer buffer = DefaultSuperRenderTypeBuffer.getInstance();

        boolean drew = false;
        for (Map.Entry<UUID, Beam> entry : ACTIVE.entrySet()) {
            if (entry.getValue().render(poses, buffer, camera, partialTick, ownerOf(level, entry.getKey()), level)) {
                drew = true;
            }
        }

        if (drew) buffer.draw();
    }

    private static CompressionBeamOwner ownerOf(Level level, UUID id) {
        Player player = level.getPlayerByUUID(id);
        if (player != null) return new PlayerOwner(player);
        return SubspaceCompressorClient.owner(id);
    }

    private record PlayerOwner(Player player) implements CompressionBeamOwner {
        @Override
        public Vec3 muzzle(float partialTick) {
            return muzzleOf(this.player, partialTick);
        }

        @Override
        public Vec3 aimOrigin() {
            return this.player.getEyePosition();
        }

        @Override
        public Vec3 aimDirection() {
            return this.player.getViewVector(1.0F);
        }

        @Override
        public double range() {
            return RANGE;
        }

        @Override
        public double scale() {
            double scale = Pym.entities().scaleOf(this.player);
            return ScaleBounds.isValid(scale) ? scale : ScaleBounds.FULL;
        }

        @Override
        public Entity emitter() {
            return this.player;
        }

        @Override
        public EntityCompressionTargeting.Target entityTarget(double range) {
            return EntityCompressionTargeting.find(this.player, range);
        }

        @Override
        public void chargedUp() {
            recoil(this.player.getUUID());
        }
    }

    private static Vec3 muzzleOf(Player player, float partialTick) {
        Vec3 tracked = CompressionGunMuzzleTracker.muzzle(player.getUUID(), partialTick);
        if (tracked != null) return tracked;

        boolean mainHand = player.getUsedItemHand() == InteractionHand.MAIN_HAND;

        double x = Mth.lerp(partialTick, player.xo, player.getX());
        double y = Mth.lerp(partialTick, player.yo, player.getY());
        double z = Mth.lerp(partialTick, player.zo, player.getZ());
        Vec3 start = new Vec3(x, y + player.getEyeHeight(), z);

        float yaw = (float) ((Mth.lerp(partialTick, player.yRotO, player.getYRot())) / -180.0F * Math.PI);
        float pitch = (float) ((Mth.lerp(partialTick, player.xRotO, player.getXRot())) / -180.0F * Math.PI);

        int flip = mainHand == (player.getMainArm() == HumanoidArm.RIGHT) ? -1 : 1;
        double scale = Pym.entities().renderScale(player, partialTick);
        Vec3 local = new Vec3(flip * BARREL_OFFSET.x, BARREL_OFFSET.y, BARREL_OFFSET.z)
                .scale(ScaleBounds.isValid(scale) ? scale : ScaleBounds.FULL);
        return start.add(local.xRot(pitch).yRot(yaw));
    }

    private record Landing(Vec3 point, boolean struck, boolean targetSurface, UUID surfaceId, Vec3 plotPoint) {
        Landing(Vec3 point, boolean struck, boolean targetSurface) {
            this(point, struck, targetSurface, null, null);
        }

        double surfaceScale(Level level) {
            ClientSubLevel subLevel = surface(level);
            double scale = subLevel == null ? ScaleBounds.FULL : Pym.scale().of(subLevel);
            return ScaleBounds.isValid(scale) ? scale : ScaleBounds.FULL;
        }

        Vec3 resolve(Level level) {
            ClientSubLevel subLevel = this.plotPoint == null ? null : surface(level);
            if (subLevel == null) return this.point;
            Vector3d world = subLevel.renderPose().transformPosition(
                    new Vector3d(this.plotPoint.x, this.plotPoint.y, this.plotPoint.z));
            return new Vec3(world.x, world.y, world.z);
        }

        private ClientSubLevel surface(Level level) {
            if (this.surfaceId == null) return null;
            SubLevelContainer container = SubLevelContainer.getContainer(level);
            SubLevel found = container == null ? null : container.getSubLevel(this.surfaceId);
            return found instanceof ClientSubLevel subLevel && !subLevel.isRemoved() ? subLevel : null;
        }
    }

    private static Landing endpointOf(CompressionBeamOwner owner, Level level, UUID lockedTarget) {
        double gravity = owner.gravity();
        if (gravity > 0.0D) return arcEndpointOf(owner, level, lockedTarget, gravity);
        double range = owner.range();
        Vec3 eye = owner.aimOrigin();
        Vec3 look = owner.aimDirection();
        Vec3 end = eye.add(look.scale(range));

        BlockHitResult hit = owner.clip(level, eye, end);

        EntityCompressionTargeting.Target entityTarget = owner.entityTarget(range);
        if (entityTarget != null) {
            return new Landing(entityTarget.hitPos(), true, false);
        }

        if (hit == null || hit.getType() == HitResult.Type.MISS) {
            return new Landing(eye.add(look.scale(range * MISS_REACH_FRACTION * owner.scale())), false, false);
        }
        return hitLanding(level, hit, lockedTarget);
    }

    private static Landing arcEndpointOf(CompressionBeamOwner owner, Level level, UUID lockedTarget, double gravity) {
        double range = owner.range();
        Entity emitter = owner.emitter();
        List<Vec3> arc = CannonArc.points(owner.aimOrigin(), owner.aimDirection(), range, gravity);
        for (int i = 1; i < arc.size(); i++) {
            Vec3 from = arc.get(i - 1);
            Vec3 to = arc.get(i);
            Vec3 piece = to.subtract(from);
            double span = piece.length();
            if (span < 1.0E-9D) continue;
            EntityCompressionTargeting.Target entityTarget =
                    EntityCompressionTargeting.findAlong(level, from, piece.scale(1.0D / span), span, emitter, false);
            if (entityTarget != null) return new Landing(entityTarget.hitPos(), true, false);
            BlockHitResult hit = owner.clip(level, from, to);
            if (hit != null && hit.getType() != HitResult.Type.MISS) return hitLanding(level, hit, lockedTarget);
        }
        return new Landing(CannonArc.along(arc, range * MISS_REACH_FRACTION * owner.scale()), false, false);
    }

    private static Landing hitLanding(Level level, BlockHitResult hit, UUID lockedTarget) {
        SubLevel found = Sable.HELPER.getContaining(level, hit.getBlockPos());
        if (!(found instanceof ClientSubLevel subLevel) || subLevel.isRemoved()) {
            return new Landing(
                    hit.getLocation(),
                    true,
                    lockedTarget != null && lockedTarget.equals(CompressionFieldRenderer.rootOf(idOf(found))));
        }

        Pose3dc pose = subLevel.renderPose();
        Vector3dc position = pose.position();
        Vector3dc rotationPoint = pose.rotationPoint();
        Vector3dc scale = pose.scale();

        org.joml.Vector3d local = new org.joml.Vector3d(
                hit.getLocation().x - rotationPoint.x(),
                hit.getLocation().y - rotationPoint.y(),
                hit.getLocation().z - rotationPoint.z()
        ).mul(scale.x(), scale.y(), scale.z());

        pose.orientation().transform(local);
        return new Landing(
                new Vec3(local.x + position.x(), local.y + position.y(), local.z + position.z()),
                true,
                lockedTarget != null && lockedTarget.equals(CompressionFieldRenderer.rootOf(idOf(found))),
                idOf(found), hit.getLocation());
    }

    private static UUID idOf(SubLevel subLevel) {
        return subLevel == null ? null : subLevel.getUniqueId();
    }

    private static Vec3 silhouettePoint(
            Level level,
            UUID subLevelId,
            Vec3 eye,
            Vec3 look
    ) {
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return null;

        SubLevel found = container.getSubLevel(subLevelId);
        if (!(found instanceof ClientSubLevel subLevel) || subLevel.isRemoved()) return null;

        SubLevelShape shape = Pym.shape(subLevel);
        Pose3dc pose = subLevel.renderPose();

        if (shape != null && pose != null) {
            Vector3d localEye = pose.transformPositionInverse(
                    new Vector3d(eye.x, eye.y, eye.z));
            Vector3d localTip = pose.transformPositionInverse(
                    new Vector3d(eye.x + look.x * RANGE, eye.y + look.y * RANGE, eye.z + look.z * RANGE));

            Vector3d localDirection = new Vector3d(localTip).sub(localEye);
            double localLength = localDirection.length();
            if (localLength > 1.0E-6D) {
                localDirection.div(localLength);

                Vector3d local = shape.closestPointToRay(localEye, localDirection, localLength);
                if (local != null) {
                    Vector3d world = pose.transformPosition(new Vector3d(local));
                    return new Vec3(world.x, world.y, world.z);
                }
            }
        }

        var box = subLevel.boundingBox();
        if (box == null) return null;

        Vec3 onBox = new Vec3(
                (box.minX() + box.maxX()) * 0.5D,
                (box.minY() + box.maxY()) * 0.5D,
                (box.minZ() + box.maxZ()) * 0.5D);

        for (int i = 0; i < 3; i++) {
            double along = Math.max(0.0D, Math.min(RANGE, onBox.subtract(eye).dot(look)));
            Vec3 onRay = eye.add(look.scale(along));
            onBox = new Vec3(
                    Mth.clamp(onRay.x, box.minX(), box.maxX()),
                    Mth.clamp(onRay.y, box.minY(), box.maxY()),
                    Mth.clamp(onRay.z, box.minZ(), box.maxZ()));
        }

        return onBox;
    }

    private static void spawnImpactParticles(
            Level level,
            Vec3 point,
            Vec3 towardsMuzzle,
            float energy,
            double scale
    ) {
        int count = IMPACT_PARTICLES_PER_TICK + (energy > 0.35F ? IMPACT_PARTICLES_SURGE : 0);
        try (ParticleScale.Scope ignored = ParticleScale.emitAt(scale)) {
            for (int i = 0; i < count; i++) {
                Vec3 velocity = towardsMuzzle.scale(IMPACT_SPEED).add(
                        (RANDOM.nextDouble() - 0.5D) * IMPACT_SPREAD,
                        (RANDOM.nextDouble() - 0.5D) * IMPACT_SPREAD,
                        (RANDOM.nextDouble() - 0.5D) * IMPACT_SPREAD);

                level.addParticle(
                        RANDOM.nextInt(4) == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK,
                        point.x, point.y, point.z,
                        velocity.x, velocity.y, velocity.z);
            }
        }
    }

    private static final class StableLine extends LineOutline {
        private final org.joml.Vector3f direction = new org.joml.Vector3f();
        private final org.joml.Quaternionf rotation = new org.joml.Quaternionf();

        @Override
        protected void renderInner(
                PoseStack poses, com.mojang.blaze3d.vertex.VertexConsumer consumer, Vec3 camera, float partialTick,
                float width, org.joml.Vector4f color, int lightmap, boolean disableNormals
        ) {
            this.direction.set((float) (this.end.x - this.start.x), (float) (this.end.y - this.start.y),
                    (float) (this.end.z - this.start.z));
            float length = this.direction.length();
            if (length < 1.0E-6F) return;
            this.direction.div(length);
            this.rotation.rotationTo(0.0F, 0.0F, 1.0F, this.direction.x, this.direction.y, this.direction.z);
            poses.pushPose();
            poses.translate(this.start.x - camera.x, this.start.y - camera.y, this.start.z - camera.z);
            poses.mulPose(this.rotation);
            bufferCuboidLine(poses.last(), consumer, new org.joml.Vector3f(), net.minecraft.core.Direction.SOUTH,
                    length, width, color, lightmap, disableNormals);
            poses.popPose();
        }
    }

    private static final class Beam {
        private final CompressionConduitPath path = new CompressionConduitPath();
        private final List<Landing> history = new ArrayList<>();
        private final LineOutline line = new StableLine();
        private final UUID owner;
        private final double phase;
        private double ownerScale = ScaleBounds.FULL;
        private float width = 1.0F;
        private double gravity;
        private Vec3 heading = new Vec3(0.0D, 0.0D, -1.0D);
        private float energy;
        private float chargeTicks;
        private int releaseAge;
        private long ticks;
        private long strokeStart = -1L;
        private long chargedAt = -1L;
        private boolean firing = true;
        private boolean growing;
        private volatile UUID lockedTarget;
        private volatile boolean targetSurface;
        private volatile Vec3 endpoint;
        private UUID establishedSurfaceTarget;
        private Landing attached;
        private Landing previousAttached;
        private UUID surgeTarget;
        private long fieldPulseAt = Long.MAX_VALUE;
        private Vec3 lastMuzzle;
        private Entity lastEmitter;
        private ClientSubLevel lastHost;
        private MuzzleFlash.Placement lastFlash;

        private Beam(UUID owner) {
            this.owner = owner;
            this.phase = (owner.hashCode() & 0xFFFF) * PHASE_STEP;
            this.line.getParams()
                    .colored(SHRINK_COLOUR)
                    .disableLineNormals()
                    .lineWidth(LINE_WIDTH);
        }

        private void stop() {
            this.firing = false;
            this.releaseAge = 0;
            this.path.freeze();
            this.lockedTarget = null;
            this.targetSurface = false;
            this.establishedSurfaceTarget = null;
            this.attached = null;
            finishPendingPulse();
        }

        private float muzzleGlow(float partialTick) {
            if (this.chargedAt < 0L) return 0.0F;
            if (!this.firing) return Mth.clamp(1.0F - (this.releaseAge + partialTick) / RELEASE_TICKS, 0.0F, 1.0F);
            return Mth.clamp((this.ticks - this.chargedAt + partialTick) / GLOW_IN_TICKS, 0.0F, 1.0F);
        }

        private boolean canCarry() {
            return this.firing && this.chargeTicks >= CHARGE_TICKS && this.path.reach() > MIN_CARRY_REACH;
        }

        private void beginSurge(UUID target) {
            finishPendingPulse();
            this.surgeTarget = target;
            this.fieldPulseAt = this.ticks + SURGE_TRAVEL_TICKS;
            this.strokeStart = this.ticks;
            this.energy = 1.0F;
        }

        private void finishPendingPulse() {
            if (this.surgeTarget != null) CompressionFieldRenderer.pulse(this.surgeTarget, this.owner);
            this.surgeTarget = null;
            this.fieldPulseAt = Long.MAX_VALUE;
        }

        private boolean tick(CompressionBeamOwner owner, Level level) {
            this.ticks++;
            this.energy *= SURGE_DECAY;
            if (this.ticks >= this.fieldPulseAt) finishPendingPulse();
            if (!this.firing) return !this.path.initialized() || ++this.releaseAge >= RELEASE_TICKS;
            if (owner == null) return false;

            this.ownerScale = owner.scale();
            this.gravity = owner.gravity();
            if (this.gravity > 0.0D) this.heading = owner.aimDirection();
            Vec3 muzzle = owner.muzzle(1.0F);
            if (owner.precharged()) this.chargeTicks = CHARGE_TICKS;
            boolean charging = this.chargeTicks < CHARGE_TICKS;
            this.chargeTicks = Math.min(CHARGE_TICKS, this.chargeTicks + 1.0F);
            if (charging && this.chargeTicks >= CHARGE_TICKS) owner.chargedUp();
            if (this.chargedAt < 0L && this.chargeTicks >= CHARGE_TICKS) this.chargedAt = this.ticks;
            UUID target = this.lockedTarget;
            Landing landing = endpointOf(owner, level, target);
            this.endpoint = landing.point();
            this.targetSurface = target != null && landing.targetSurface();
            if (this.chargeTicks < CHARGE_TICKS) return false;

            if (this.history.isEmpty()) {
                for (int i = 0; i <= AIM_DELAY_TICKS; i++) this.history.add(landing);
            } else {
                this.history.add(0, landing);
                this.history.remove(this.history.size() - 1);
            }
            Landing delayed = this.history.get(AIM_DELAY_TICKS);
            boolean established = this.attached != null
                    || this.targetSurface && target.equals(this.establishedSurfaceTarget);
            Vec3[] guide = guide(level, muzzle, target);
            double fullLength = CompressionConduitPath.length(guide);
            double speed = Math.max(TRAVEL_SPEED * this.ownerScale, fullLength / MAX_TRAVEL_TICKS);
            speed = Math.min(speed, Math.max(fullLength / MIN_TRAVEL_TICKS, 1.0E-6D));
            this.path.update(guide, established ? fullLength : speed);
            boolean reached = this.path.reached();
            if (this.targetSurface && reached) this.establishedSurfaceTarget = target;
            else if (!this.targetSurface && target == null) this.establishedSurfaceTarget = null;
            this.previousAttached = this.attached;
            this.attached = reached && delayed.struck() ? delayed : null;
            if (reached && this.targetSurface) CompressionFieldRenderer.nucleate(target, landing.point());
            if (reached && delayed.struck()) {
                Vec3 tip = this.path.tip();
                Vec3 back = muzzle.subtract(tip);
                double scale = Math.min(this.ownerScale, delayed.surfaceScale(level));
                Minecraft minecraft = Minecraft.getInstance();
                if (back.lengthSqr() > 1.0E-6D && (level != minecraft.level || !minecraft.isPaused())) {
                    spawnImpactParticles(level, tip, back.normalize(), this.energy, scale);
                }
            }
            return false;
        }

        private Vec3[] guide(Level level, Vec3 muzzle, UUID target) {
            Vec3[] result = new Vec3[CompressionConduitPath.GUIDE_SEGMENTS + 1];
            Vec3[] targets = new Vec3[AIM_DELAY_TICKS + 1];
            for (int i = 0; i < targets.length; i++) targets[i] = this.history.get(i).resolve(level);
            boolean sealed = this.targetSurface && target != null && CompressionFieldRenderer.isSealed(target);
            double length = muzzle.distanceTo(targets[AIM_DELAY_TICKS]);
            double wobble = JITTER_AMPLITUDE * length
                    * (1.0D + SURGE_WOBBLE / NODE_RADIUS_BASE * this.energy)
                    * (sealed ? SEALED_JITTER : 1.0D);
            double wave = 2.0D * Math.PI * length / (JITTER_WAVELENGTH * this.ownerScale);
            double time = this.ticks * JITTER_RATE;
            for (int i = 0; i < result.length; i++) {
                double t = i / (double) CompressionConduitPath.GUIDE_SEGMENTS;
                double delay = t * AIM_DELAY_TICKS;
                int low = (int) delay;
                int high = Math.min(low + 1, AIM_DELAY_TICKS);
                double envelope = Math.sin(t * Math.PI) * wobble;
                double along = t * wave;
                double jx = Math.sin(this.phase + along * 1.00D + time * 1.63D);
                double jy = Math.sin(this.phase * 1.3D + along * 1.27D - time * 1.91D);
                double jz = Math.sin(this.phase * 1.7D + along * 0.83D + time * 1.17D);
                Vec3 aim = targets[low].lerp(targets[high], delay - low);
                double flight = this.gravity > 0.0D ? CannonArc.time(muzzle, this.heading, aim) : 0.0D;
                double bow = this.gravity * flight * flight * t * (1.0D - t);
                result[i] = muzzle.lerp(aim, t).add(jx * envelope, jy * envelope + bow, jz * envelope);
            }
            result[0] = muzzle;
            result[result.length - 1] = targets[AIM_DELAY_TICKS];
            return result;
        }

        private boolean render(
                PoseStack poses,
                SuperRenderTypeBuffer buffer,
                Vec3 camera,
                float partialTick,
                CompressionBeamOwner owner,
                Level level
        ) {
            if (owner != null) {
                this.lastMuzzle = owner.muzzle(partialTick);
                this.width = owner.beamWidth();
                this.lastEmitter = owner.emitter();
                this.lastHost = owner.hostSubLevel();
                this.lastFlash = owner.flash(partialTick);
            } else if (this.firing) {
                return false;
            }
            if (this.lastMuzzle == null) return false;
            Vec3 frameTip = null;
            if (this.firing && this.attached != null && this.attached.surfaceId() != null
                    && this.previousAttached != null
                    && Objects.equals(this.previousAttached.surfaceId(), this.attached.surfaceId())
                    && Objects.equals(this.previousAttached.plotPoint(), this.attached.plotPoint())) {
                frameTip = this.attached.resolve(level);
            }
            int segments = Mth.clamp((int) Math.round(this.path.length() / (SEGMENT_SPACING * this.ownerScale)),
                    MIN_SEGMENTS, MAX_SEGMENTS);
            List<Vec3> points = this.path.frame(partialTick, this.lastMuzzle, frameTip, this.path.length() / segments);
            if (points.size() < 2) return false;
            float cut = this.firing
                    ? 1.0F
                    : 1.0F - (this.releaseAge + partialTick) / RELEASE_TICKS * (1.0F + CompressionConduitMaterial.BREAK_BAND);
            if (cut <= -CompressionConduitMaterial.BREAK_BAND) return false;

            int base = this.growing ? GROW_COLOUR : SHRINK_COLOUR;
            float age = this.strokeStart < 0L ? -1.0F : this.ticks + partialTick - 1.0F - this.strokeStart;
            float surge = age >= 0.0F && age < SURGE_TRAVEL_TICKS ? age / SURGE_TRAVEL_TICKS : -1.0F;
            LineEmitter.firedBy(this.line.getParams(), this.lastEmitter);
            LineEmitter.onSubLevel(this.line.getParams(), this.lastHost);
            int count = points.size() - 1;
            for (int i = 0; i < count; i++) {
                float t = i / (float) Math.max(1, count - 1);
                float collapse = CompressionConduitMaterial.collapse((i + 0.5F) / count, cut);
                if (collapse <= MIN_COLLAPSE) continue;
                float swell = 1.0F;
                float heat = 0.0F;
                if (surge >= 0.0F) {
                    float nearness = 1.0F - Mth.clamp(Math.abs(t - surge) / SURGE_WIDTH, 0.0F, 1.0F);
                    heat = nearness * nearness;
                    swell = 1.0F + SURGE_SWELL * heat;
                }
                float taper = Mth.lerp(t, WIDTH_AT_MUZZLE, WIDTH_AT_TIP);
                this.line.getParams()
                        .lineWidth(LINE_WIDTH * this.width * taper * swell * collapse)
                        .colored(heat <= 0.0F ? base : CompressionConduitMaterial.tint(base, heat));
                this.line.set(points.get(i), points.get(i + 1)).render(poses, buffer, camera, partialTick);
            }
            List<Vec3> relative = points.stream().map(point -> point.subtract(camera)).toList();
            CompressionConduitMaterial.draw(poses, buffer, relative, base,
                    CONDUIT_RADIUS * this.width * this.ownerScale, CONDUIT_TEXTURE_SCALE * this.ownerScale,
                    this.ticks + partialTick, age, this.attached != null, cut);
            MuzzleFlash.placed(poses, buffer, this.lastFlash, camera, this.growing, muzzleGlow(partialTick));
            return true;
        }
    }

    static final class Detached {
        private final Beam beam;

        private Detached(UUID id, boolean growing) {
            this.beam = new Beam(id);
            this.beam.growing = growing;
        }

        void growing(boolean growing) {
            this.beam.growing = growing;
        }

        boolean firing() {
            return this.beam.firing;
        }

        void stop() {
            if (this.beam.firing) this.beam.stop();
        }

        boolean tick(CompressionBeamOwner owner, Level level) {
            return this.beam.tick(owner, level);
        }

        boolean render(
                PoseStack poses, SuperRenderTypeBuffer buffer, Vec3 camera, float partialTick,
                CompressionBeamOwner owner, Level level
        ) {
            return this.beam.render(poses, buffer, camera, partialTick, owner, level);
        }
    }
}
