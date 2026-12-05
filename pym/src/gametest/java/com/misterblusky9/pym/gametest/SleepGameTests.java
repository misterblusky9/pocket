package com.misterblusky9.pym.gametest;

import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.internal.entity.EntityScaleTracker;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintConfiguration;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@GameTestHolder(Pym.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SleepGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final double SCALE = 1.0D / 32.0D;

    @GameTest(template = "empty48", timeoutTicks = 200, batch = "sleep")
    public static void wakeInsideTinyHouse(GameTestHelper helper) {
        List<BlockPos> blocks = new ArrayList<>();
        for (int x = 1; x <= 7; x++) {
            for (int z = 1; z <= 7; z++) {
                for (int y = 2; y <= 6; y++) {
                    boolean shell = y == 2 || y == 6 || x == 1 || x == 7 || z == 1 || z == 7;
                    if (!shell) continue;
                    BlockPos pos = new BlockPos(x, y, z);
                    helper.setBlock(pos, Blocks.IRON_BLOCK);
                    blocks.add(helper.absolutePos(pos));
                }
            }
        }
        BlockPos foot = new BlockPos(3, 3, 4);
        BlockPos head = foot.east();
        BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        helper.setBlock(foot, bed.setValue(BedBlock.PART, BedPart.FOOT));
        helper.setBlock(head, bed.setValue(BedBlock.PART, BedPart.HEAD));
        blocks.add(helper.absolutePos(foot));
        blocks.add(helper.absolutePos(head));

        BlockPos min = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos max = helper.absolutePos(new BlockPos(7, 6, 7));
        ServerSubLevel craft = SubLevelAssemblyHelper.assembleBlocks(helper.getLevel(), min, blocks, new BoundingBox3i(min, max));
        helper.assertTrue(craft != null && !craft.isRemoved(), "Sable did not assemble the house");
        helper.assertTrue(Pym.resize().request(craft).scaleTo(SCALE).immediate().submit().accepted(), "resize refused");

        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "pym-sleeper"), ClientInformation.createDefault());
        helper.assertTrue(EntityScaleTracker.set(player, SCALE, 0), "could not scale the player");
        player.refreshDimensions();

        BlockPos[] plotHead = new BlockPos[1];
        helper.startSequence()
                .thenExecuteAfter(1, () -> pin(helper, craft))
                .thenIdle(30)
                .thenExecute(() -> {
                    plotHead[0] = findHead(helper, craft);
                    helper.assertTrue(plotHead[0] != null, "bed head not found in the plot");
                    Vector3d stand = new Vector3d(plotHead[0].getX() + 0.5D, plotHead[0].getY() + 0.0D, plotHead[0].getZ() + 1.5D);
                    Vector3d world = craft.logicalPose().transformPosition(stand);
                    player.setPos(world.x, world.y, world.z);
                    log("before sleep", craft, player);
                    player.startSleeping(plotHead[0]);
                    log("asleep", craft, player);
                    player.stopSleepInBed(true, true);
                    log("woke", craft, player);
                })
                .thenExecuteFor(20, () -> player.move(MoverType.SELF, new Vec3(0.0D, -0.08D * SCALE, 0.0D)))
                .thenExecute(() -> {
                    Vector3d local = log("settled", craft, player);
                    BoundingBox3ic plot = craft.getPlot().getBoundingBox();
                    LOGGER.info("[sleep] plot bounds {}..{} {}..{} {}..{}, bed head {}",
                            plot.minX(), plot.maxX(), plot.minY(), plot.maxY(), plot.minZ(), plot.maxZ(), plotHead[0]);
                    boolean inside = local.x > plot.minX() + 1 && local.x < plot.maxX()
                            && local.z > plot.minZ() + 1 && local.z < plot.maxZ()
                            && local.y >= plot.minY() + 1 - 0.1D && local.y < plot.maxY();
                    helper.assertTrue(inside, String.format(Locale.ROOT, "woke outside the house at plot %.3f %.3f %.3f",
                            local.x, local.y, local.z));
                })
                .thenSucceed();
    }

    private static Vector3d log(String stage, ServerSubLevel craft, ServerPlayer player) {
        Vector3d local = craft.logicalPose().transformPositionInverse(new Vector3d(player.getX(), player.getY(), player.getZ()));
        LOGGER.info(String.format(Locale.ROOT, "[sleep] %s: world %.4f %.4f %.4f plot %.3f %.3f %.3f pose %s box %.4fx%.4f",
                stage, player.getX(), player.getY(), player.getZ(), local.x, local.y, local.z,
                player.getPose(), player.getBbWidth(), player.getBbHeight()));
        return local;
    }

    private static BlockPos findHead(GameTestHelper helper, ServerSubLevel craft) {
        BoundingBox3ic plot = craft.getPlot().getBoundingBox();
        for (BlockPos pos : BlockPos.betweenClosed(plot.minX(), plot.minY(), plot.minZ(), plot.maxX(), plot.maxY(), plot.maxZ())) {
            BlockState state = helper.getLevel().getBlockState(pos);
            if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD) return pos.immutable();
        }
        return null;
    }

    private static void pin(GameTestHelper helper, ServerSubLevel craft) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(helper.getLevel());
        helper.assertTrue(container != null, "no sublevel container");
        BoundingBox3ic plot = craft.getPlot().getBoundingBox();
        Vector3d anchor = new Vector3d(
                (plot.minX() + plot.maxX() + 1) * 0.5D,
                (plot.minY() + plot.maxY() + 1) * 0.5D,
                (plot.minZ() + plot.maxZ() + 1) * 0.5D);
        Pose3dc pose = craft.logicalPose();
        Vector3d world = pose.transformPosition(new Vector3d(anchor));
        helper.assertTrue(container.physicsSystem().getPipeline().addConstraint(
                        craft, null, new FixedConstraintConfiguration(anchor, world, new Quaterniond(pose.orientation()))) != null,
                "could not pin the craft");
    }

    private SleepGameTests() {}
}
