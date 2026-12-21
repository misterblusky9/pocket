package com.misterblusky9.pocket.pocket;

import com.misterblusky9.pocket.compat.Hats;
import com.misterblusky9.pocket.item.PocketCaseItem;
import com.misterblusky9.pym.api.Detached;
import com.misterblusky9.pym.api.Hosted;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

public final class DeployerBoxing {
    public static @Nullable ServerSubLevel target(Level level, BlockPos deployer, Direction facing,
                                                  Player player, ItemStack held) {
        if (!(level instanceof ServerLevel) || player == null || !PocketCaseItem.isContainer(held)) return null;
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return null;

        SubLevel own = Sable.HELPER.getContaining(level, deployer);
        AABB cell = reach(own, deployer.relative(facing, 2));
        Vec3 centre = cell.getCenter();

        ServerSubLevel best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (SubLevel candidate : container.getAllSubLevels()) {
            if (candidate == own || candidate.isRemoved() || !(candidate instanceof ServerSubLevel server)) continue;
            BoundingBox3dc bounds = candidate.boundingBox();
            if (bounds == null || !cell.intersects(bounds.minX(), bounds.minY(), bounds.minZ(),
                    bounds.maxX(), bounds.maxY(), bounds.maxZ())) continue;
            if (Hats.get().standBuild(server) == null && (Detached.isOpen(server) || Hosted.isHosted(server))) continue;
            if (!PocketedSubLevelEvents.claims(player, server, held)) continue;
            double distance = centre.distanceToSqr(
                    (bounds.minX() + bounds.maxX()) * 0.5D,
                    (bounds.minY() + bounds.maxY()) * 0.5D,
                    (bounds.minZ() + bounds.maxZ()) * 0.5D);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = server;
            }
        }
        return best;
    }

    public static boolean box(Level level, BlockPos deployer, Direction facing, Player player) {
        ItemStack held = player.getMainHandItem();
        ServerSubLevel target = target(level, deployer, facing, player, held);
        if (target == null) return false;
        PocketedSubLevelEvents.capture((ServerLevel) level, player, target, held);
        return true;
    }

    private static AABB reach(@Nullable SubLevel own, BlockPos cell) {
        if (own == null) return new AABB(cell);
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        for (int corner = 0; corner < 8; corner++) {
            Vector3d world = own.logicalPose().transformPosition(new Vector3d(
                    cell.getX() + (corner & 1), cell.getY() + (corner >> 1 & 1), cell.getZ() + (corner >> 2 & 1)));
            minX = Math.min(minX, world.x);
            minY = Math.min(minY, world.y);
            minZ = Math.min(minZ, world.z);
            maxX = Math.max(maxX, world.x);
            maxY = Math.max(maxY, world.y);
            maxZ = Math.max(maxZ, world.z);
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private DeployerBoxing() {}
}
