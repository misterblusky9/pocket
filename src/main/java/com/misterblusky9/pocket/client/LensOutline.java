package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlock;
import com.misterblusky9.pocket.block.ShrinkpadBlock;
import com.misterblusky9.pocket.block.SubspaceCompressorCoreBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllShapes;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;

public final class LensOutline {
    private static final float ALPHA = 0.4F;
    private static final double FLANGE_DEPTH = 1.0D;
    private static final double CASE_HALF = 4.0D;
    private static final double SHRINKPAD_CASE_DEPTH = 4.0D;
    private static final double CORE_CASE_DEPTH = 6.0D;
    private static final double CANNON_CASE_DEPTH = 4.0D;
    private static final double NODE_HALF = 3.0D;
    private static final double NODE_DEPTH = 1.0D;
    private static final VoxelShaper CANNON_BASE_BODY =
            new AllShapes.Builder(Block.box(1, 0, 0, 15, 16, 16)).forHorizontal(Direction.NORTH);

    private LensOutline() {}

    public static void render(RenderHighlightEvent.Block event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        BlockPos pos = event.getTarget().getBlockPos();
        BlockState state = minecraft.level.getBlockState(pos);
        Block block = state.getBlock();
        if (!(block instanceof ShrinkpadBlock
                || block instanceof SubspaceCompressorCoreBlock
                || block instanceof MountedCompressionCannonBaseBlock)) return;
        event.setCanceled(true);

        Vec3 camera = event.getCamera().getPosition();
        Lines lines = new Lines(event.getPoseStack().last(),
                event.getMultiBufferSource().getBuffer(RenderType.lines()),
                pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);

        if (block instanceof ShrinkpadBlock) {
            lines.shape(Shapes.block());
            for (Direction side : Direction.Plane.HORIZONTAL) {
                ShrinkpadBlock.Port port = state.getValue(ShrinkpadBlock.port(side));
                if (port == ShrinkpadBlock.Port.INPUT) lines.lens(side, SHRINKPAD_CASE_DEPTH);
                else if (port == ShrinkpadBlock.Port.NONE) lines.diamond(side, NODE_HALF, 0.0D, NODE_DEPTH);
            }
        } else if (block instanceof SubspaceCompressorCoreBlock) {
            lines.shape(Shapes.block());
            lines.lens(SubspaceCompressorCoreBlock.facing(state), CORE_CASE_DEPTH);
        } else {
            Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
            lines.shape(CANNON_BASE_BODY.get(facing));
            lines.lens(facing.getOpposite(), CANNON_CASE_DEPTH);
        }
    }

    private record Lines(PoseStack.Pose pose, VertexConsumer consumer, double x, double y, double z) {
        void shape(VoxelShape shape) {
            shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> line(x1, y1, z1, x2, y2, z2));
        }

        void lens(Direction side, double caseDepth) {
            diamond(side, CASE_HALF, FLANGE_DEPTH, FLANGE_DEPTH + caseDepth);
        }

        void diamond(Direction side, double half, double near, double far) {
            double reach = half * Mth.SQRT_OF_TWO;
            double[][] ring = {{8.0D + reach, 8.0D}, {8.0D, 8.0D + reach}, {8.0D - reach, 8.0D}, {8.0D, 8.0D - reach}};
            Vec3[] inner = new Vec3[4];
            Vec3[] outer = new Vec3[4];
            for (int i = 0; i < 4; i++) {
                inner[i] = onSide(side, ring[i][0], ring[i][1], -near);
                outer[i] = onSide(side, ring[i][0], ring[i][1], -far);
            }
            for (int i = 0; i < 4; i++) {
                int next = (i + 1) % 4;
                line(inner[i], inner[next]);
                line(outer[i], outer[next]);
                line(inner[i], outer[i]);
            }
        }

        private static Vec3 onSide(Direction side, double px, double py, double pz) {
            return switch (side) {
                case SOUTH -> new Vec3(16.0D - px, py, 16.0D - pz).scale(1.0D / 16.0D);
                case EAST -> new Vec3(16.0D - pz, py, px).scale(1.0D / 16.0D);
                case WEST -> new Vec3(pz, py, 16.0D - px).scale(1.0D / 16.0D);
                default -> new Vec3(px, py, pz).scale(1.0D / 16.0D);
            };
        }

        private void line(Vec3 from, Vec3 to) {
            line(from.x, from.y, from.z, to.x, to.y, to.z);
        }

        private void line(double x1, double y1, double z1, double x2, double y2, double z2) {
            float nx = (float) (x2 - x1);
            float ny = (float) (y2 - y1);
            float nz = (float) (z2 - z1);
            float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
            if (length <= 1.0E-6F) return;
            nx /= length;
            ny /= length;
            nz /= length;
            consumer.addVertex(pose, (float) (x1 + x), (float) (y1 + y), (float) (z1 + z))
                    .setColor(0.0F, 0.0F, 0.0F, ALPHA)
                    .setNormal(pose, nx, ny, nz);
            consumer.addVertex(pose, (float) (x2 + x), (float) (y2 + y), (float) (z2 + z))
                    .setColor(0.0F, 0.0F, 0.0F, ALPHA)
                    .setNormal(pose, nx, ny, nz);
        }
    }
}
