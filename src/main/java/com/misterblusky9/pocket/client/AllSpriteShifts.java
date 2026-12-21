package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.block.ModBlocks;

import com.simibubi.create.Create;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogCTBehaviour;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.CTType;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;

import net.createmod.catnip.data.Couple;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.createmod.catnip.render.SpriteShifter;

import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

public class AllSpriteShifts {

	public static final CTSpriteShiftEntry BLUEPRINT_CASING_SHIFT = omni("blueprint_casing");
	public static final CTSpriteShiftEntry SHRINKRAY_CASING_SHIFT = omni("shrinkray_casing");
    public static final CTSpriteShiftEntry PEARLESCENT_SHRINKRAY_CASING_SHIFT = omni("pearlescent_shrinkray_casing");

    public static void init() {}

	// so this isn't neccesary if you use the Create Registrate
    public static void registerConnectivity(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CreateClient.CASING_CONNECTIVITY.makeCasing(ModBlocks.BLUEPRINT_CASING.get(), BLUEPRINT_CASING_SHIFT);
            CreateClient.CASING_CONNECTIVITY.make(ModBlocks.BLUEPRINT_ENCASED_SHAFT.get(), BLUEPRINT_CASING_SHIFT,
                    (state, face) -> face.getAxis() != state.getValue(EncasedShaftBlock.AXIS));
            CreateClient.CASING_CONNECTIVITY.make(ModBlocks.BLUEPRINT_ENCASED_COGWHEEL.get(), BLUEPRINT_CASING_SHIFT,
                    AllSpriteShifts::cogFaceConnects);
            CreateClient.CASING_CONNECTIVITY.make(ModBlocks.BLUEPRINT_ENCASED_LARGE_COGWHEEL.get(), BLUEPRINT_CASING_SHIFT,
                    AllSpriteShifts::cogFaceConnects);
			CreateClient.CASING_CONNECTIVITY.makeCasing(ModBlocks.SHRINKRAY_CASING.get(), SHRINKRAY_CASING_SHIFT);
            CreateClient.CASING_CONNECTIVITY.makeCasing(ModBlocks.PEARLESCENT_SHRINKRAY_CASING.get(), PEARLESCENT_SHRINKRAY_CASING_SHIFT);
        });
    }

    private static boolean cogFaceConnects(BlockState state, Direction face) {
        return face.getAxis() == state.getValue(EncasedCogwheelBlock.AXIS)
                && !state.getValue(face.getAxisDirection() == Direction.AxisDirection.POSITIVE
                ? EncasedCogwheelBlock.TOP_SHAFT : EncasedCogwheelBlock.BOTTOM_SHAFT);
    }

    public static void swap(ModelEvent.ModifyBakingResult event) {
        wrap(event, ModBlocks.BLUEPRINT_CASING.get(), new EncasedCTBehaviour(BLUEPRINT_CASING_SHIFT));
        wrap(event, ModBlocks.BLUEPRINT_ENCASED_SHAFT.get(), new EncasedCTBehaviour(BLUEPRINT_CASING_SHIFT));
        wrap(event, ModBlocks.BLUEPRINT_ENCASED_COGWHEEL.get(),
                new EncasedCogCTBehaviour(BLUEPRINT_CASING_SHIFT, Couple.create(BLUEPRINT_CASING_SHIFT, BLUEPRINT_CASING_SHIFT)));
        wrap(event, ModBlocks.BLUEPRINT_ENCASED_LARGE_COGWHEEL.get(), new EncasedCogCTBehaviour(BLUEPRINT_CASING_SHIFT));
		wrap(event, ModBlocks.SHRINKRAY_CASING.get(), new EncasedCTBehaviour(SHRINKRAY_CASING_SHIFT));
        wrap(event, ModBlocks.PEARLESCENT_SHRINKRAY_CASING.get(), new EncasedCTBehaviour(PEARLESCENT_SHRINKRAY_CASING_SHIFT));
    }

    static void wrap(ModelEvent.ModifyBakingResult event, Block block,
                             ConnectedTextureBehaviour behaviour) {
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            ModelResourceLocation location = BlockModelShaper.stateToModelLocation(state);
            BakedModel original = event.getModels().get(location);
            if (original != null) event.getModels().put(location, new CTModel(original, behaviour));
        }
    }

    // this is almost exactly how Create registers its sprite shifts
    private static CTSpriteShiftEntry omni(String name) {
		return getCT(AllCTTypes.OMNIDIRECTIONAL, name);
	}

	private static CTSpriteShiftEntry horizontal(String name) {
		return getCT(AllCTTypes.HORIZONTAL, name);
	}

	private static CTSpriteShiftEntry vertical(String name) {
		return getCT(AllCTTypes.VERTICAL, name);
	}

	private static CTSpriteShiftEntry getCT(CTType type, String blockTextureName, String connectedTextureName) {
		return CTSpriteShifter.getCT(type, ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/" + blockTextureName),
			ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/" + connectedTextureName + "_connected"));
	}

	private static CTSpriteShiftEntry getCT(CTType type, String blockTextureName) {
		return getCT(type, blockTextureName, blockTextureName);
	}
}
