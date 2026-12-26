package com.misterblusky9.pocket.network;

import com.misterblusky9.pocket.compat.Hats;
import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.compat.simulated.CrossScaleWeldSync;
import com.misterblusky9.pocket.compat.simulated.CrossScaleWelds;
import com.misterblusky9.pocket.compat.simulated.JointGroups;
import com.misterblusky9.pocket.compat.simulated.WandLocks;
import com.misterblusky9.pocket.compat.simulated.WeldGeometry;
import com.misterblusky9.pocket.compat.simulated.WeldRecord;
import com.misterblusky9.pocket.compat.simulated.WeldStore;
import com.misterblusky9.pocket.compat.simulated.WeldRuntime;
import com.misterblusky9.pocket.item.ModItems;
import com.misterblusky9.pym.api.Hosted;
import com.misterblusky9.pym.api.Pym;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record CrossScaleWeldPayload(
        BlockPos smallPos,
        BlockPos bigPos,
        Direction smallFacing,
        Direction bigFacing,
        InteractionHand hand,
        double hitX,
        double hitY,
        double hitZ,
        int snapMode,
        int rotationDegrees,
        int snapFineness
) implements CustomPacketPayload {
    public static final Type<CrossScaleWeldPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "cross_scale_weld")
    );
    private static final double MIN_REACH = 8.0D;
    private static final double REACH_SLACK = 1.0D;
    private static final double FACE_HALF_DIAGONAL = Math.sqrt(0.5D);

    public static final StreamCodec<RegistryFriendlyByteBuf, CrossScaleWeldPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, packet) -> {
                        BlockPos.STREAM_CODEC.encode(buf, packet.smallPos());
                        BlockPos.STREAM_CODEC.encode(buf, packet.bigPos());
                        Direction.STREAM_CODEC.encode(buf, packet.smallFacing());
                        Direction.STREAM_CODEC.encode(buf, packet.bigFacing());
                        buf.writeByte(packet.hand() == InteractionHand.MAIN_HAND ? 0 : 1);
                        buf.writeDouble(packet.hitX());
                        buf.writeDouble(packet.hitY());
                        buf.writeDouble(packet.hitZ());
                        buf.writeByte(packet.snapMode());
                        buf.writeShort(packet.rotationDegrees());
                        buf.writeByte(packet.snapFineness());
                    },
                    buf -> new CrossScaleWeldPayload(
                            BlockPos.STREAM_CODEC.decode(buf),
                            BlockPos.STREAM_CODEC.decode(buf),
                            Direction.STREAM_CODEC.decode(buf),
                            Direction.STREAM_CODEC.decode(buf),
                            buf.readUnsignedByte() == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND,
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readUnsignedByte(),
                            buf.readUnsignedShort(),
                            buf.readUnsignedByte())
            );

    @Override
    public Type<CrossScaleWeldPayload> type() {
        return TYPE;
    }

    public void handle(ServerPlayer player) {
        if (player == null || this.smallPos == null || this.bigPos == null
                || this.smallFacing == null || this.bigFacing == null) return;
        if (!validHit(this.hitX) || !validHit(this.hitY) || !validHit(this.hitZ)) return;
        if (this.rotationDegrees >= 360) return;
        if (this.snapFineness != 1 && this.snapFineness != 2 && this.snapFineness != 4) return;

        ServerLevel level = player.serverLevel();
        ItemStack glue = player.getItemInHand(this.hand);
        if (!glue.is(ModItems.GLUE_GUN.get())) return;

        if (!withinReach(player, player.getEyePosition(), this.smallPos, this.smallFacing,
                this.bigPos, new Vec3(this.hitX, this.hitY, this.hitZ))) {
            message(player, CrossScaleWelds.Refusal.OUT_OF_RANGE);
            return;
        }

        Hats.get().wake(level, this.smallPos);
        Hats.get().wake(level, this.bigPos);
        CrossScaleWelds.Weld weld = CrossScaleWelds.Weld.resolve(
                level,
                this.smallPos,
                this.smallFacing,
                null,
                this.bigPos,
                this.bigFacing,
                new Vec3(this.hitX, this.hitY, this.hitZ),
                mode(),
                this.snapFineness);
        if (weld == null) {
            message(player, CrossScaleWelds.Refusal.CANNOT_WELD);
            return;
        }
        if (!commit(level, player, weld, this.rotationDegrees)) return;

        glue.hurtAndBreak(1, player, LivingEntity.getSlotForHand(this.hand));
        player.awardStat(Stats.ITEM_USED.get(glue.getItem()));
    }

    public static boolean commit(ServerLevel level, ServerPlayer player, CrossScaleWelds.Weld weld, int rotationDegrees) {
        CrossScaleWelds.Refusal refusal = weld.check();
        if (!refusal.allowed()) {
            message(player, refusal);
            return false;
        }

        if (!(weld.small() instanceof ServerSubLevel small)) return false;
        ServerSubLevel big = weld.big() instanceof ServerSubLevel subLevel ? subLevel : null;
        if (!weld.worldAnchored() && big == null) return false;

        ServerSubLevelContainer container = ServerSubLevelContainer.getContainer(level);
        if (container == null) return false;
        if (big != null && Pym.connections().areJoined(small, big)) {
            message(player, CrossScaleWelds.Refusal.ALREADY_CONNECTED);
            return false;
        }
        boolean mounting = weld.mounting();
        if (!CrossScaleWelds.componentSettled(container, small.getUniqueId())
                || (big != null && !mounting && !CrossScaleWelds.componentSettled(container, big.getUniqueId()))) {
            message(player, CrossScaleWelds.Refusal.SCALE_CHANGING);
            return false;
        }
        Set<UUID> riders = new LinkedHashSet<>();
        List<UUID> unlocked = List.of();
        if (mounting) {
            JointGroups.Assembly craft = JointGroups.assembly(container, small);
            unlocked = WandLocks.unlock(level, craft.members());
            if (!unlocked.isEmpty()) craft = JointGroups.assembly(container, small);
            CrossScaleWelds.Refusal blocked = mountRefusal(container, small, craft);
            if (!blocked.allowed()) {
                WandLocks.relock(level, unlocked);
                message(player, blocked);
                return false;
            }
            for (ServerSubLevel member : craft.members()) riders.add(member.getUniqueId());
        }

        WeldRecord record = weld.toRecord(
                UUID.randomUUID(), CrossScaleWelds.weldOrientation(weld, rotationDegrees));
        if (mounting && !Hats.get().mount(big, riders, record.smallSubLevel(), record.orientation(),
                record.anchorFor(true), record.anchorFor(false))) {
            WandLocks.relock(level, unlocked);
            message(player, CrossScaleWelds.Refusal.CANNOT_WELD);
            return false;
        }
        WeldStore.get(level).add(record);
        WeldRuntime.markNew(level, record.weldId());
        CrossScaleWeldSync.broadcast(level);
        return true;
    }

    private static CrossScaleWelds.Refusal mountRefusal(ServerSubLevelContainer container, ServerSubLevel small,
                                                        JointGroups.Assembly craft) {
        if (CrossScaleWelds.snapshot(container).worldAnchored(small.getUniqueId()))
            return CrossScaleWelds.Refusal.WELDED_TO_WORLD;
        if (craft.tiedToWorld()) return CrossScaleWelds.Refusal.ATTACHED_TO_WORLD;
        if (!craft.complete()) return CrossScaleWelds.Refusal.ATTACHMENT_UNLOADED;
        for (ServerSubLevel member : craft.members()) {
            if (Hosted.isHosted(member)) return CrossScaleWelds.Refusal.CANNOT_WELD;
            if (!Pym.scale().isSettled(member.getUniqueId())) return CrossScaleWelds.Refusal.SCALE_CHANGING;
        }
        return CrossScaleWelds.Refusal.NONE;
    }

    public static boolean withinReach(ServerPlayer player, Vec3 eye, BlockPos smallPos, Direction smallFacing,
                                      BlockPos bigPos, Vec3 bigHit) {
        Vector3d smallFace = WeldGeometry.faceCentre(smallPos, smallFacing);
        Vector3d bigFace = new Vector3d(
                bigPos.getX() + bigHit.x, bigPos.getY() + bigHit.y, bigPos.getZ() + bigHit.z);
        return withinReach(player, eye, smallPos, smallFace, FACE_HALF_DIAGONAL)
                && withinReach(player, eye, bigPos, bigFace, 0.0D);
    }

    private static boolean withinReach(ServerPlayer player, Vec3 eye, BlockPos pos, Vector3d point, double faceSlack) {
        ServerLevel level = player.serverLevel();
        Vector3d world = new Vector3d(point);
        double scale = 1.0D;
        SubLevel subLevel = Sable.HELPER.getContaining(level, pos);
        if (subLevel != null) {
            var shown = Hosted.presented(subLevel);
            (shown != null ? shown : subLevel.logicalPose()).transformPosition(world);
            double own = Pym.scale().of(subLevel);
            if (Double.isFinite(own) && own > 0.0D) scale = own;
        }
        double distance = world.distance(eye.x, eye.y, eye.z);
        double reach = Math.max(MIN_REACH, player.blockInteractionRange() + REACH_SLACK)
                + faceSlack * scale;
        return Double.isFinite(distance) && distance <= reach;
    }

    private WeldGeometry.SnapMode mode() {
        WeldGeometry.SnapMode[] modes = WeldGeometry.SnapMode.values();
        return this.snapMode >= 0 && this.snapMode < modes.length
                ? modes[this.snapMode]
                : WeldGeometry.SnapMode.SMART;
    }

    private static boolean validHit(double value) {
        return Double.isFinite(value) && value >= -0.01D && value <= 1.01D;
    }

    private static void message(ServerPlayer player, CrossScaleWelds.Refusal refusal) {
        Component message = refusal.component();
        if (message != null) player.displayClientMessage(message, true);
    }
}
