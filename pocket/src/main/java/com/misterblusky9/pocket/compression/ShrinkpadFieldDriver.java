package com.misterblusky9.pocket.compression;

import com.misterblusky9.pocket.block.ShrinkpadBlock;
import com.misterblusky9.pocket.block.ShrinkpadBlockEntity;
import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pym.api.Detached;
import com.misterblusky9.pym.api.Hosted;
import com.misterblusky9.pym.api.PlotContents;
import com.misterblusky9.pym.api.Pym;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.content.blocks.lasers.LaserBehaviour;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ShrinkpadFieldDriver {
    private static final int RESCAN_TICKS = 5;
    private static final int MISS_GRACE_TICKS = 10;
    private static final Map<Key, Field> FIELDS = new HashMap<>();

    private final MachineBeamDriver.Host source;
    private final boolean syncsPads;
    private @Nullable Set<BlockPos> floor;
    private @Nullable Field field;

    public ShrinkpadFieldDriver(MachineBeamDriver.Host source) {
        this(source, false);
    }

    public ShrinkpadFieldDriver(MachineBeamDriver.Host source, boolean syncsPads) {
        this.source = source;
        this.syncsPads = syncsPads;
    }

    public void tick(ServerLevel level, @Nullable BlockPos fed) {
        if (fed == null || !ShrinkpadBlock.isPad(level.getBlockState(fed))) {
            clear();
            return;
        }
        if (this.floor == null || !this.floor.contains(fed) || !ShrinkpadBlock.intact(level, this.floor)) {
            this.floor = ShrinkpadBlock.floor(level, fed);
        }
        if (this.floor == null) {
            clear();
            return;
        }
        if (this.syncsPads && level.getBlockEntity(fed) instanceof ShrinkpadBlockEntity padEntity) {
            padEntity.fed(this.source.wantedScale() > ScaleBounds.FULL);
        }
        Key key = new Key(level.dimension(), anchor(this.floor));
        Field shared = FIELDS.computeIfAbsent(key, Field::new);
        if (shared != this.field) {
            leave();
            this.field = shared;
        }
        shared.feed(this, level, fed.immutable(), this.floor);
    }

    public boolean working() {
        return this.field != null && this.field.working();
    }

    public @Nullable Boolean growing() {
        return this.field == null ? null : this.field.growing();
    }

    public void clear() {
        leave();
        this.floor = null;
    }

    private void leave() {
        Field old = this.field;
        this.field = null;
        if (old != null && old.merged.leave(this)) {
            old.clear();
            FIELDS.remove(old.key, old);
        }
    }

    private static BlockPos anchor(Set<BlockPos> floor) {
        BlockPos anchor = null;
        for (BlockPos pos : floor) {
            if (anchor == null || pos.asLong() < anchor.asLong()) anchor = pos;
        }
        return anchor == null ? BlockPos.ZERO : anchor.immutable();
    }

    private record Key(ResourceKey<Level> dimension, BlockPos anchor) {}

    private static final class Field {
        private final Key key;
        private final MergedFeed merged = new MergedFeed();
        private final Map<UUID, PadBeam> beams = new HashMap<>();
        private @Nullable ServerLevel level;
        private @Nullable Set<BlockPos> floor;
        private BlockPos pad = BlockPos.ZERO;
        private @Nullable Map<UUID, Touch> touched;
        private long scannedAt = Long.MIN_VALUE;
        private long tickedAt = Long.MIN_VALUE;

        private Field(Key key) {
            this.key = key;
        }

        private void feed(ShrinkpadFieldDriver feeder, ServerLevel level, BlockPos fed, Set<BlockPos> floor) {
            if (this.level != level) {
                clear();
                this.level = level;
            }
            long now = level.getGameTime();
            this.merged.see(feeder, feeder.source, now);
            this.floor = floor;
            if (this.tickedAt == now) return;
            this.tickedAt = now;
            this.merged.prune(now);
            this.pad = fed;
            for (BlockPos floorPad : floor) {
                if (level.getBlockEntity(floorPad) instanceof ShrinkpadBlockEntity floorEntity) floorEntity.lit();
            }

            SubLevel host = Sable.HELPER.getContaining(level, this.pad);
            if (host != null && host.isRemoved()) host = null;
            OrientedBox field = OrientedBox.of(host == null ? null : host.logicalPose(), ShrinkpadBlock.fieldBox(floor));
            List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class, field.bounds(),
                    entity -> entity.isAlive() && !entity.isSpectator() && !(entity instanceof ArmorStand)
                            && field.overlaps(entity.getBoundingBox()));

            Set<UUID> present = new HashSet<>();
            for (LivingEntity entity : inside) present.add(entity.getUUID());
            Map<UUID, Touch> crafts = touching(level, host, field);
            present.addAll(crafts.keySet());
            Iterator<Map.Entry<UUID, PadBeam>> stale = this.beams.entrySet().iterator();
            while (stale.hasNext()) {
                Map.Entry<UUID, PadBeam> entry = stale.next();
                if (present.contains(entry.getKey())) continue;
                entry.getValue().driver.clearTarget(true);
                stale.remove();
            }

            for (LivingEntity entity : inside) {
                PadBeam beam = this.beams.computeIfAbsent(entity.getUUID(), id -> new PadBeam());
                beam.entity = entity;
                beam.driver.tick(level);
            }
            for (Map.Entry<UUID, Touch> craft : crafts.entrySet()) {
                PadBeam beam = this.beams.computeIfAbsent(craft.getKey(), id -> new PadBeam());
                beam.craft = craft.getValue();
                beam.driver.tick(level);
            }
        }

        private record Touch(ServerSubLevel subLevel, BlockPos localPos, long seenAt) {}

        private Map<UUID, Touch> touching(ServerLevel level, @Nullable SubLevel host, OrientedBox field) {
            long now = level.getGameTime();
            if (now - this.scannedAt < RESCAN_TICKS && this.touched != null) {
                this.touched.values().removeIf(touch -> touch.subLevel.isRemoved());
                return this.touched;
            }
            this.scannedAt = now;
            Map<UUID, Touch> found = new LinkedHashMap<>();
            Set<UUID> claimed = new HashSet<>();
            SubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container != null) {
                AABB reach = field.bounds();
                List<ServerSubLevel> candidates = new ArrayList<>();
                for (SubLevel raw : container.getAllSubLevels()) {
                    if (!(raw instanceof ServerSubLevel subLevel) || subLevel == host || subLevel.isRemoved()) continue;
                    if (subLevel.getUniqueId() == null) continue;
                    if (!Hosted.editable(subLevel) || !Detached.rules(subLevel).interact()) continue;
                    BoundingBox3dc bounds = subLevel.boundingBox();
                    if (bounds == null || !reach.intersects(bounds.minX(), bounds.minY(), bounds.minZ(),
                            bounds.maxX(), bounds.maxY(), bounds.maxZ())) continue;
                    candidates.add(subLevel);
                }
                candidates.sort(Comparator.comparing(subLevel -> !this.beams.containsKey(subLevel.getUniqueId())));
                for (ServerSubLevel subLevel : candidates) {
                    UUID id = subLevel.getUniqueId();
                    if (claimed.contains(id)) continue;
                    PlotContents contents = Pym.resize().contents(subLevel);
                    if (contents.hasNoShrinkBlock() || contents.blocks() > Pym.resize().shrunkBlockLimit()) continue;
                    Set<ServerSubLevel> group = Pym.connections().resizeGroup(subLevel, false);
                    if (host != null && group.contains(host)) {
                        claim(claimed, group);
                        continue;
                    }
                    BlockPos contact = contact(level, subLevel, field);
                    if (contact == null) continue;
                    found.put(id, new Touch(subLevel, contact, now));
                    claimed.add(id);
                    claim(claimed, group);
                }
            }
            if (this.touched != null) {
                for (Map.Entry<UUID, Touch> previous : this.touched.entrySet()) {
                    Touch touch = previous.getValue();
                    if (found.containsKey(previous.getKey()) || claimed.contains(previous.getKey())) continue;
                    if (touch.subLevel.isRemoved() || now - touch.seenAt > MISS_GRACE_TICKS) continue;
                    found.put(previous.getKey(), touch);
                }
            }
            this.touched = found;
            return found;
        }

        private static void claim(Set<UUID> claimed, Set<ServerSubLevel> group) {
            for (ServerSubLevel member : group) {
                if (member.getUniqueId() != null) claimed.add(member.getUniqueId());
            }
        }

        private static @Nullable BlockPos contact(ServerLevel level, ServerSubLevel subLevel, OrientedBox field) {
            var plot = subLevel.getPlot().getBoundingBox();
            if (plot == null) return null;
            Pose3dc pose = subLevel.logicalPose();
            double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
            for (Vector3d worldCorner : field.corners()) {
                Vector3d corner = pose.transformPositionInverse(worldCorner);
                minX = Math.min(minX, corner.x);
                minY = Math.min(minY, corner.y);
                minZ = Math.min(minZ, corner.z);
                maxX = Math.max(maxX, corner.x);
                maxY = Math.max(maxY, corner.y);
                maxZ = Math.max(maxZ, corner.z);
            }
            int x0 = Math.max(plot.minX(), (int) Math.floor(minX)), x1 = Math.min(plot.maxX(), (int) Math.floor(maxX));
            int y0 = Math.max(plot.minY(), (int) Math.floor(minY)), y1 = Math.min(plot.maxY(), (int) Math.floor(maxY));
            int z0 = Math.max(plot.minZ(), (int) Math.floor(minZ)), z1 = Math.min(plot.maxZ(), (int) Math.floor(maxZ));
            if (x0 > x1 || y0 > y1 || z0 > z1) return null;

            Vector3d centre = field.centre();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            BlockPos best = null;
            double bestDistance = Double.MAX_VALUE;
            for (int sectionY = y0 >> 4; sectionY <= y1 >> 4; sectionY++) {
                List<Slice> slices = new ArrayList<>();
                for (int chunkX = x0 >> 4; chunkX <= x1 >> 4; chunkX++) {
                    for (int chunkZ = z0 >> 4; chunkZ <= z1 >> 4; chunkZ++) {
                        LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                        int index = chunk.getSectionIndexFromSectionY(sectionY);
                        if (index < 0 || index >= chunk.getSections().length) continue;
                        LevelChunkSection section = chunk.getSection(index);
                        if (section.hasOnlyAir()) continue;
                        slices.add(new Slice(section,
                                Math.max(x0, chunkX << 4), Math.min(x1, (chunkX << 4) + 15),
                                Math.max(z0, chunkZ << 4), Math.min(z1, (chunkZ << 4) + 15)));
                    }
                }
                if (slices.isEmpty()) continue;
                int layerTop = Math.min(y1, (sectionY << 4) + 15);
                for (int y = Math.max(y0, sectionY << 4); y <= layerTop; y++) {
                    for (Slice slice : slices) {
                        for (int x = slice.x0; x <= slice.x1; x++) {
                            for (int z = slice.z0; z <= slice.z1; z++) {
                                BlockState state = slice.section.getBlockState(x & 15, y & 15, z & 15);
                                if (state.isAir()) continue;
                                cursor.set(x, y, z);
                                if (ShrinkSturdy.is(level, cursor, state)) continue;
                                VoxelShape shape = state.getCollisionShape(level, cursor);
                                if (shape.isEmpty() || !touches(field, pose, shape, x, y, z)) continue;
                                Vector3d world = pose.transformPosition(new Vector3d(x + 0.5D, y + 0.5D, z + 0.5D));
                                double distance = world.distanceSquared(centre);
                                if (distance < bestDistance) {
                                    bestDistance = distance;
                                    best = cursor.immutable();
                                }
                            }
                        }
                    }
                    if (best != null) return best;
                }
            }
            return null;
        }

        private record Slice(LevelChunkSection section, int x0, int x1, int z0, int z1) {}

        private static boolean touches(OrientedBox field, Pose3dc pose, VoxelShape shape, int x, int y, int z) {
            for (AABB part : shape.toAabbs()) {
                if (field.overlaps(OrientedBox.of(pose, part.move(x, y, z)))) return true;
            }
            return false;
        }

        private boolean working() {
            for (PadBeam beam : this.beams.values()) {
                if (beam.driver.hasTarget()) return true;
            }
            return false;
        }

        private @Nullable Boolean growing() {
            for (PadBeam beam : this.beams.values()) {
                if (beam.driver.hasTarget()) return beam.driver.isGrowing();
            }
            return null;
        }

        private void clear() {
            for (PadBeam beam : this.beams.values()) beam.driver.clearTarget(true);
            this.beams.clear();
            this.floor = null;
            this.touched = null;
            this.tickedAt = Long.MIN_VALUE;
        }

        private final class PadBeam implements MachineBeamDriver.Host {
            private final MachineBeamDriver driver = new MachineBeamDriver(this);
            private @Nullable LivingEntity entity;
            private @Nullable Touch craft;

            @Override
            public @Nullable Level hostLevel() {
                return merged.hostLevel();
            }

            @Override
            public BlockPos hostPos() {
                return pad;
            }

            @Override
            public @Nullable LaserBehaviour laser() {
                return null;
            }

            @Override
            public Couple<Vec3> beam() {
                Vec3 base = Vec3.atBottomCenterOf(pad).add(0.0D, ShrinkpadBlock.TOP, 0.0D);
                return Couple.create(base, base.add(0.0D, ShrinkpadBlock.FIELD_HEIGHT, 0.0D));
            }

            @Override
            public float beamLength() {
                return (float) ShrinkpadBlock.FIELD_HEIGHT;
            }

            @Override
            public double goalScale() {
                return merged.goalScale();
            }

            @Override
            public double wantedScale() {
                return merged.wantedScale();
            }

            @Override
            public ScaleBounds bounds() {
                return merged.bounds();
            }

            @Override
            public ScaleBounds fuelled(ScaleBounds range) {
                return merged.fuelled(range);
            }

            @Override
            public double transitionTicks() {
                return merged.transitionTicks();
            }

            @Override
            public BeamSession.Pace pace() {
                return merged.pace();
            }

            @Override
            public int acquireSlowdown() {
                return merged.acquireSlowdown();
            }

            @Override
            public boolean hostRemoved() {
                return merged.hostRemoved();
            }

            @Override
            public boolean targetsContraptions() {
                return this.craft != null && merged.targetsContraptions();
            }

            @Override
            public boolean carriesRiders() {
                return false;
            }

            @Override
            public boolean targetsEntities() {
                return this.entity != null && merged.targetsEntities();
            }

            @Override
            public WideBeam.@Nullable Trace wideBeam() {
                Couple<Vec3> beam = beam();
                if (this.craft != null) {
                    return new WideBeam.Trace(beam.getFirst(), new Vec3(0.0D, 1.0D, 0.0D), 0.0D,
                            ShrinkpadBlock.FIELD_HEIGHT, 0.0D, null, this.craft.subLevel, this.craft.localPos, null);
                }
                if (this.entity == null) return null;
                return new WideBeam.Trace(beam.getFirst(), new Vec3(0.0D, 1.0D, 0.0D), 0.0D,
                        ShrinkpadBlock.FIELD_HEIGHT, 0.0D, null, null, null, this.entity);
            }
        }
    }
}
