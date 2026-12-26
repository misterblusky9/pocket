package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.compat.Hats;
import com.misterblusky9.pocket.compat.simulated.CrossScaleWelds;
import com.misterblusky9.pocket.compat.simulated.WeldGeometry;
import com.misterblusky9.pocket.network.CrossScaleWeldPayload;
import com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = PocketSized.MOD_ID)
public final class DeployerGluing {
    private record Spot(BlockPos pos, Direction facing, Vec3 hit) {}

    private static final Map<DeployerFakePlayer, Spot> FIRST = new WeakHashMap<>();

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof DeployerFakePlayer deployer)
                || !(event.getLevel() instanceof ServerLevel level)) return;
        ItemStack gun = event.getItemStack();
        if (!gun.is(ModItems.GLUE_GUN.get())) return;

        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        Spot first = FIRST.get(deployer);
        if (first == null && (Sable.HELPER.getContaining(level, pos) == null
                || state.is(HeldInteractionPriority.TAKES_HELD_ITEMS))) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);

        Spot aimed = aim(level, deployer, pos, state);
        if (first == null) {
            if (aimed != null) FIRST.put(deployer, aimed);
            return;
        }
        FIRST.remove(deployer);
        if (aimed == null) return;

        Hats.get().wake(level, first.pos());
        Hats.get().wake(level, aimed.pos());
        CrossScaleWelds.Weld picked = CrossScaleWelds.Weld.resolve(level, first.pos(), first.facing(), first.hit(),
                aimed.pos(), aimed.facing(), aimed.hit(), WeldGeometry.SnapMode.SMART);
        if (picked == null || !picked.check().allowed()) return;

        Vec3 bigHit = picked.startedSmall(first.pos()) ? aimed.hit() : first.hit();
        if (!CrossScaleWeldPayload.withinReach(deployer, eye(level, deployer), picked.smallPos(),
                picked.smallFacing(), picked.bigPos(), bigHit)) return;

        CrossScaleWelds.Weld weld = CrossScaleWelds.Weld.resolve(level, picked.smallPos(), picked.smallFacing(), null,
                picked.bigPos(), picked.bigFacing(), bigHit, WeldGeometry.SnapMode.SMART);
        if (weld == null || !CrossScaleWeldPayload.commit(level, deployer, weld, 0)) return;

        gun.hurtAndBreak(1, deployer, EquipmentSlot.MAINHAND);
        deployer.awardStat(Stats.ITEM_USED.get(gun.getItem()));
    }

    private static @Nullable Spot aim(ServerLevel level, DeployerFakePlayer deployer, BlockPos pos, BlockState state) {
        Vec3 origin = deployer.position();
        Vec3 end = origin.add(deployer.getLookAngle());
        SubLevel own = Sable.HELPER.getContaining(level, origin);
        SubLevel target = Sable.HELPER.getContaining(level, pos);
        if (own != target) {
            origin = into(target, out(own, origin));
            end = into(target, out(own, end));
        }

        VoxelShape shape = state.getShape(level, pos);
        BlockHitResult hit = shape.isEmpty() ? null : shape.clip(origin, end, pos);
        if (hit == null) hit = Shapes.block().clip(origin, end, pos);
        if (hit == null) return null;
        Vec3 location = hit.getLocation();
        return new Spot(pos.immutable(), hit.getDirection(),
                new Vec3(location.x - pos.getX(), location.y - pos.getY(), location.z - pos.getZ()));
    }

    private static Vec3 eye(ServerLevel level, DeployerFakePlayer deployer) {
        Vec3 origin = deployer.position();
        return out(Sable.HELPER.getContaining(level, origin), origin);
    }

    private static Vec3 out(@Nullable SubLevel subLevel, Vec3 local) {
        if (subLevel == null) return local;
        Vector3d world = subLevel.logicalPose().transformPosition(new Vector3d(local.x, local.y, local.z));
        return new Vec3(world.x, world.y, world.z);
    }

    private static Vec3 into(@Nullable SubLevel subLevel, Vec3 world) {
        if (subLevel == null) return world;
        Vector3d local = subLevel.logicalPose().transformPositionInverse(new Vector3d(world.x, world.y, world.z));
        return new Vec3(local.x, local.y, local.z);
    }

    private DeployerGluing() {}
}
