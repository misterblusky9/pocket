package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.block.ModBlocks;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.content.fluids.PipeAttachmentModel;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogCTBehaviour;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.CTType;
import net.createmod.catnip.data.Couple;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

public final class ShrinkrayCasingModel {
    public static final CTSpriteShiftEntry SHIFT = omni("shrinkray_casing");
    public static final CTSpriteShiftEntry PEARLESCENT_SHIFT = omni("pearlescent_shrinkray_casing");
    private static final CTSpriteShiftEntry COG_SIDE = ct(AllCTTypes.VERTICAL, "shrinkray_encased_cogwheel_side");
    private static final CTSpriteShiftEntry COG_OTHERSIDE = ct(AllCTTypes.HORIZONTAL, "shrinkray_encased_cogwheel_side");
    private static final CTSpriteShiftEntry PEARLESCENT_COG_SIDE =
            ct(AllCTTypes.VERTICAL, "pearlescent_shrinkray_encased_cogwheel_side");
    private static final CTSpriteShiftEntry PEARLESCENT_COG_OTHERSIDE =
            ct(AllCTTypes.HORIZONTAL, "pearlescent_shrinkray_encased_cogwheel_side");

    private static CTSpriteShiftEntry omni(String name) {
        return ct(AllCTTypes.OMNIDIRECTIONAL, name);
    }

    private static CTSpriteShiftEntry ct(CTType type, String name) {
        return CTSpriteShifter.getCT(type,
                ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/" + name),
                ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/" + name + "_connected"));
    }

    public static void init() {}

    public static void registerConnectivity(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CreateClient.CASING_CONNECTIVITY.makeCasing(ModBlocks.SHRINKRAY_CASING.get(), SHIFT);
            CreateClient.CASING_CONNECTIVITY.makeCasing(ModBlocks.PEARLESCENT_SHRINKRAY_CASING.get(), PEARLESCENT_SHIFT);
            encased(ModBlocks.SHRINKRAY_ENCASED_SHAFT.get(), ModBlocks.SHRINKRAY_ENCASED_COGWHEEL.get(),
                    ModBlocks.SHRINKRAY_ENCASED_LARGE_COGWHEEL.get(), SHIFT);
            encased(ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_SHAFT.get(), ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_COGWHEEL.get(),
                    ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_LARGE_COGWHEEL.get(), PEARLESCENT_SHIFT);
            pipe(ModBlocks.SHRINKRAY_ENCASED_FLUID_PIPE.get(), SHIFT);
            pipe(ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_FLUID_PIPE.get(), PEARLESCENT_SHIFT);
        });
    }

    private static void encased(Block shaft, Block cogwheel, Block largeCogwheel, CTSpriteShiftEntry shift) {
        CreateClient.CASING_CONNECTIVITY.make(shaft, shift,
                (state, face) -> face.getAxis() != state.getValue(EncasedShaftBlock.AXIS));
        CreateClient.CASING_CONNECTIVITY.make(cogwheel, shift, ShrinkrayCasingModel::cogFaceConnects);
        CreateClient.CASING_CONNECTIVITY.make(largeCogwheel, shift, ShrinkrayCasingModel::cogFaceConnects);
    }

    private static void pipe(Block block, CTSpriteShiftEntry shift) {
        CreateClient.CASING_CONNECTIVITY.make(block, shift,
                (state, face) -> !state.getValue(EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(face)));
    }

    private static boolean cogFaceConnects(BlockState state, Direction face) {
        return face.getAxis() == state.getValue(EncasedCogwheelBlock.AXIS)
                && !state.getValue(face.getAxisDirection() == Direction.AxisDirection.POSITIVE
                ? EncasedCogwheelBlock.TOP_SHAFT : EncasedCogwheelBlock.BOTTOM_SHAFT);
    }

    public static void swap(ModelEvent.ModifyBakingResult event) {
        BlueprintCasingModel.wrap(event, ModBlocks.SHRINKRAY_CASING.get(), new EncasedCTBehaviour(SHIFT));
        BlueprintCasingModel.wrap(event, ModBlocks.PEARLESCENT_SHRINKRAY_CASING.get(), new EncasedCTBehaviour(PEARLESCENT_SHIFT));
        BlueprintCasingModel.wrap(event, ModBlocks.SHRINKRAY_ENCASED_SHAFT.get(), new EncasedCTBehaviour(SHIFT));
        BlueprintCasingModel.wrap(event, ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_SHAFT.get(),
                new EncasedCTBehaviour(PEARLESCENT_SHIFT));
        BlueprintCasingModel.wrap(event, ModBlocks.SHRINKRAY_ENCASED_COGWHEEL.get(),
                new EncasedCogCTBehaviour(SHIFT, Couple.create(COG_SIDE, COG_OTHERSIDE)));
        BlueprintCasingModel.wrap(event, ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_COGWHEEL.get(),
                new EncasedCogCTBehaviour(PEARLESCENT_SHIFT, Couple.create(PEARLESCENT_COG_SIDE, PEARLESCENT_COG_OTHERSIDE)));
        BlueprintCasingModel.wrap(event, ModBlocks.SHRINKRAY_ENCASED_LARGE_COGWHEEL.get(), new EncasedCogCTBehaviour(SHIFT));
        BlueprintCasingModel.wrap(event, ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_LARGE_COGWHEEL.get(),
                new EncasedCogCTBehaviour(PEARLESCENT_SHIFT));
        wrapPipe(event, ModBlocks.SHRINKRAY_ENCASED_FLUID_PIPE.get(), SHIFT);
        wrapPipe(event, ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_FLUID_PIPE.get(), PEARLESCENT_SHIFT);
    }

    private static void wrapPipe(ModelEvent.ModifyBakingResult event, Block block, CTSpriteShiftEntry shift) {
        EncasedCTBehaviour behaviour = new EncasedCTBehaviour(shift);
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            ModelResourceLocation location = BlockModelShaper.stateToModelLocation(state);
            BakedModel original = event.getModels().get(location);
            if (original != null)
                event.getModels().put(location, PipeAttachmentModel.withAO(new CTModel(original, behaviour)));
        }
    }

    private ShrinkrayCasingModel() {}
}
