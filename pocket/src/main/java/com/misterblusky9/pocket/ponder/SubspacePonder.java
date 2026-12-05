package com.misterblusky9.pocket.ponder;

import com.misterblusky9.pocket.block.ModBlocks;
import com.misterblusky9.pocket.block.MountedCompressionCannonBarrelBlock;
import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlockEntity;
import com.misterblusky9.pocket.block.ShrinkpadBlock;
import com.misterblusky9.pocket.block.ShrinkrayControlsBlock;
import com.misterblusky9.pocket.block.ShrinkrayControlsBlockEntity;
import com.misterblusky9.pocket.block.SubspaceCompressorCoreBlockEntity;
import com.misterblusky9.pocket.client.PonderCannonBeam;
import com.misterblusky9.pocket.item.CompressionGunTank;
import com.misterblusky9.pym.api.client.PymPonder;
import com.misterblusky9.pym.api.client.PymPonderPalette;
import dev.simulated_team.simulated.ponder.SmoothMovementUtils;
import dev.simulated_team.simulated.ponder.instructions.CustomAnimateWorldSectionInstruction;
import it.unimi.dsi.fastutil.floats.FloatUnaryOperator;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.function.DoubleUnaryOperator;

final class SubspacePonder {
    static final int STEP = 16;
    static final int STEP_GAP = 6;
    static final int SPOOL = Mth.ceil(SubspaceCompressorCoreBlockEntity.SPOOL_TICKS);
    static final int SWITCH = SubspaceCompressorCoreBlockEntity.MODE_SWITCH_PAUSE_TICKS;

    private SubspacePonder() {}

    static int charge(int barrels) {
        return Mth.ceil(MountedCompressionCannonBaseBlockEntity.chargeTicks(barrels));
    }

    static DoubleUnaryOperator ease(FloatUnaryOperator curve) {
        return t -> curve.apply((float) t);
    }

    static final DoubleUnaryOperator SMOOTH = ease(SmoothMovementUtils.cubicSmoothing());

    static void resize(SceneBuilder scene, ElementLink<WorldSectionElement> section, Vec3 pivot, double scale) {
        PymPonder.scaleSection(scene, section, pivot, scale, STEP, SMOOTH);
    }

    static void move(SceneBuilder scene, ElementLink<WorldSectionElement> section, Vec3 by, int ticks,
                     FloatUnaryOperator curve) {
        scene.addInstruction(CustomAnimateWorldSectionInstruction.move(section, by, ticks, curve));
    }

    static void zap(SceneBuilder scene, AABB bounds, boolean growing) {
        (growing ? PymPonderPalette.YELLOW : PymPonderPalette.CYAN)
                .chaseBoundingBoxOutline(scene, bounds, bounds, 12);
        Vec3 centre = bounds.getCenter();
        scene.effects().emitParticles(centre.subtract(0.5, 0.5, 0.5),
                scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.END_ROD, Vec3.ZERO), 2, 4);
    }

    static ItemStack levititeBucket() {
        return new ItemStack(CompressionGunTank.levitite().getBucket());
    }

    static void fuel(SceneBuilder scene, BlockPos core) {
        scene.world().modifyBlockEntity(core, SubspaceCompressorCoreBlockEntity.class, compressor -> {
            IFluidHandler tank = compressor.fuelTank();
            if (tank != null) {
                tank.fill(CompressionGunTank.levititeStack(SubspaceCompressorCoreBlockEntity.TANK_CAPACITY),
                        IFluidHandler.FluidAction.EXECUTE);
            }
        });
    }

    static void fill(SceneBuilder scene, BlockPos pos, int amount) {
        scene.world().modifyBlockEntity(pos, BlockEntity.class, entity -> {
            if (entity.getLevel() == null) return;
            IFluidHandler tank = entity.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
            if (tank != null) tank.fill(CompressionGunTank.levititeStack(amount), IFluidHandler.FluidAction.EXECUTE);
        });
    }

    static void fire(SceneBuilder scene, BlockPos core, boolean firing, @Nullable Boolean growing) {
        scene.world().modifyBlockEntity(core, SubspaceCompressorCoreBlockEntity.class,
                compressor -> compressor.previewFiring(firing, growing));
    }

    static void reach(SceneBuilder scene, BlockPos core, float reach) {
        scene.world().modifyBlockEntity(core, SubspaceCompressorCoreBlockEntity.class,
                compressor -> compressor.previewReach(reach));
    }

    static void glow(SceneBuilder scene, Selection blocks, MountedCompressionCannonBarrelBlock.Glow glow) {
        scene.world().modifyBlocks(blocks, state -> state.hasProperty(MountedCompressionCannonBarrelBlock.GLOW)
                ? state.setValue(MountedCompressionCannonBarrelBlock.GLOW, glow)
                : state, false);
    }

    static void lasso(SceneBuilder scene, BlockPos base) {
        scene.addInstruction(context -> context.addElement(new PonderCannonBeam(base)));
    }

    static void feed(SceneBuilder scene, BlockPos base, boolean growing) {
        scene.world().modifyBlockEntity(base, MountedCompressionCannonBaseBlockEntity.class,
                cannon -> cannon.previewState(true, false, false, growing));
    }

    static void cannon(SceneBuilder scene, BlockPos base, boolean firing, boolean working, boolean growing) {
        scene.world().modifyBlockEntity(base, MountedCompressionCannonBaseBlockEntity.class,
                cannon -> cannon.previewState(firing, firing, working, growing));
    }

    static void lightPads(SceneBuilder scene, Selection pads, boolean lit) {
        scene.world().modifyBlocks(pads, state -> state.hasProperty(ShrinkpadBlock.LIT)
                ? state.setValue(ShrinkpadBlock.LIT, lit)
                : state, false);
    }

    static void openLens(SceneBuilder scene, BlockPos pad, Direction side) {
        scene.world().modifyBlock(pad, state -> state.setValue(ShrinkpadBlock.port(side), ShrinkpadBlock.Port.INPUT), false);
    }

    static void select(SceneBuilder scene, BlockPos controls, double scale) {
        scene.world().modifyBlockEntity(controls, ShrinkrayControlsBlockEntity.class, entity -> entity.select(scale));
    }

    static void press(SceneBuilder scene, BlockPos controls, boolean on) {
        scene.world().modifyBlock(controls, state -> state.setValue(ShrinkrayControlsBlock.POWERED, on), false);
    }

    static Vec3 controlsDisplay(BlockPos controls, Direction facing) {
        BlockState state = ModBlocks.SHRINKRAY_CONTROLS.get().defaultBlockState()
                .setValue(ShrinkrayControlsBlock.FACING, facing);
        Vec3 local = ShrinkrayControlsBlockEntity.SLOT.getLocalOffset(null, controls, state);
        return Vec3.atLowerCornerOf(controls).add(local);
    }
}
