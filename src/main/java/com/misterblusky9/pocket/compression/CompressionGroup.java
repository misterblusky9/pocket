package com.misterblusky9.pocket.compression;

import com.misterblusky9.pym.api.Pym;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class CompressionGroup {
    private static final double SPREAD_PER_TICK = 1.45D;
    static final int MIN_ACQUIRE_TICKS = 10;
    static final int MAX_ACQUIRE_TICKS = 200;

    public record Member(ServerSubLevel subLevel, BlockPos seed, float lead) {}

    private final ServerSubLevel root;
    private final List<Member> members;
    private final Set<UUID> ids;
    private final int acquireTicks;

    private CompressionGroup(ServerSubLevel root, List<Member> members, int acquireTicks) {
        this.root = root;
        this.members = Collections.unmodifiableList(members);
        Set<UUID> ids = new LinkedHashSet<>();
        for (Member member : members) ids.add(member.subLevel().getUniqueId());
        this.ids = Collections.unmodifiableSet(ids);
        this.acquireTicks = acquireTicks;
    }

    public static CompressionGroup of(ServerSubLevel root, BlockPos hitLocalPos, boolean propagate) {
        Set<ServerSubLevel> found = Pym.connections().resizeGroup(root, propagate);
        List<ServerSubLevel> others = new ArrayList<>();
        for (ServerSubLevel member : found) {
            if (member != root && !member.isRemoved() && member.getUniqueId() != null) others.add(member);
        }

        BlockPos seed = hitLocalPos == null ? BlockPos.ZERO : hitLocalPos.immutable();
        if (others.isEmpty()) {
            return new CompressionGroup(root, new ArrayList<>(List.of(new Member(root, seed, 0.0F))), soloTicks(root));
        }

        Vector3d hitWorld = root.logicalPose().transformPosition(
                new Vector3d(seed.getX() + 0.5D, seed.getY() + 0.5D, seed.getZ() + 0.5D));
        Vector3d hitRoot = new Vector3d(seed.getX() + 0.5D, seed.getY() + 0.5D, seed.getZ() + 0.5D);

        double[] union = boxInRoot(root, root);
        if (union == null) union = new double[] { hitRoot.x, hitRoot.y, hitRoot.z, hitRoot.x, hitRoot.y, hitRoot.z };
        List<double[]> boxes = new ArrayList<>();
        for (ServerSubLevel member : others) {
            double[] box = boxInRoot(root, member);
            boxes.add(box);
            if (box == null) continue;
            for (int i = 0; i < 3; i++) {
                union[i] = Math.min(union[i], box[i]);
                union[i + 3] = Math.max(union[i + 3], box[i + 3]);
            }
        }

        double span = (union[3] - union[0]) + (union[4] - union[1]) + (union[5] - union[2]);
        int ticks = clampTicks(span);

        double reach = farthest(hitRoot, union);
        List<Member> members = new ArrayList<>();
        members.add(new Member(root, seed, 0.0F));
        for (int i = 0; i < others.size(); i++) {
            ServerSubLevel member = others.get(i);
            double[] box = boxes.get(i);
            float lead = box == null || reach <= 1.0E-6D
                    ? 0.0F
                    : (float) Mth.clamp(nearest(hitRoot, box) / reach, 0.0D, 0.95D);
            members.add(new Member(member, seedIn(member, hitWorld), lead));
        }
        return new CompressionGroup(root, members, ticks);
    }

    public ServerSubLevel root() { return this.root; }

    public UUID rootId() { return this.root.getUniqueId(); }

    public List<Member> members() { return this.members; }

    public Set<UUID> ids() { return this.ids; }

    public boolean contains(UUID id) { return id != null && this.ids.contains(id); }

    public int acquireTicks() { return this.acquireTicks; }

    public boolean settled() {
        for (UUID id : this.ids) {
            if (!Pym.scale().isSettled(id)) return false;
        }
        return true;
    }

    public static int soloTicks(ServerSubLevel subLevel) {
        var bounds = subLevel.getPlot().getBoundingBox();
        if (bounds == null) return MIN_ACQUIRE_TICKS;
        double span = (bounds.maxX() - bounds.minX() + 1)
                + (bounds.maxY() - bounds.minY() + 1)
                + (bounds.maxZ() - bounds.minZ() + 1);
        return clampTicks(span);
    }

    private static int clampTicks(double span) {
        int ticks = (int) Math.round(span / SPREAD_PER_TICK);
        return Math.max(MIN_ACQUIRE_TICKS, Math.min(MAX_ACQUIRE_TICKS, ticks));
    }

    private static double[] boxInRoot(ServerSubLevel root, ServerSubLevel member) {
        var bounds = member.getPlot().getBoundingBox();
        if (bounds == null) return null;
        double[] box = {
                Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY
        };
        for (int corner = 0; corner < 8; corner++) {
            Vector3d point = new Vector3d(
                    (corner & 1) == 0 ? bounds.minX() : bounds.maxX() + 1,
                    (corner & 2) == 0 ? bounds.minY() : bounds.maxY() + 1,
                    (corner & 4) == 0 ? bounds.minZ() : bounds.maxZ() + 1);
            if (member != root) {
                point = member.logicalPose().transformPosition(point);
                point = root.logicalPose().transformPositionInverse(point);
            }
            box[0] = Math.min(box[0], point.x);
            box[1] = Math.min(box[1], point.y);
            box[2] = Math.min(box[2], point.z);
            box[3] = Math.max(box[3], point.x);
            box[4] = Math.max(box[4], point.y);
            box[5] = Math.max(box[5], point.z);
        }
        return box;
    }

    private static double nearest(Vector3d point, double[] box) {
        double dx = Math.max(0.0D, Math.max(box[0] - point.x, point.x - box[3]));
        double dy = Math.max(0.0D, Math.max(box[1] - point.y, point.y - box[4]));
        double dz = Math.max(0.0D, Math.max(box[2] - point.z, point.z - box[5]));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double farthest(Vector3d point, double[] box) {
        double dx = Math.max(Math.abs(point.x - box[0]), Math.abs(point.x - box[3]));
        double dy = Math.max(Math.abs(point.y - box[1]), Math.abs(point.y - box[4]));
        double dz = Math.max(Math.abs(point.z - box[2]), Math.abs(point.z - box[5]));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static BlockPos seedIn(ServerSubLevel member, Vector3d hitWorld) {
        Vector3d local = member.logicalPose().transformPositionInverse(new Vector3d(hitWorld));
        var bounds = member.getPlot().getBoundingBox();
        if (bounds == null) return BlockPos.containing(local.x, local.y, local.z);
        return new BlockPos(
                Mth.clamp(Mth.floor(local.x), bounds.minX(), bounds.maxX()),
                Mth.clamp(Mth.floor(local.y), bounds.minY(), bounds.maxY()),
                Mth.clamp(Mth.floor(local.z), bounds.minZ(), bounds.maxZ()));
    }
}
