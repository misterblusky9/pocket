package com.misterblusky9.pocket.fluid;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModFluids {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, PocketSized.MOD_ID);
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, PocketSized.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, PocketSized.MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PocketSized.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PocketSized.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> WARPED_BLEND_FILL = sound("fluid.warped_blend.fill");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARPED_BLEND_EMPTY = sound("fluid.warped_blend.empty");

    public static final DeferredHolder<FluidType, WarpedBlendFluidType> WARPED_BLEND_TYPE = FLUID_TYPES.register(
            "warped_blend",
            () -> new WarpedBlendFluidType(FluidType.Properties.create()
                    .descriptionId("fluid.pocket.warped_blend")
                    .viscosity(1500)
                    .density(1400)
                    .motionScale(-0.0023333332501351833D)
                    .canSwim(false)
                    .sound(SoundActions.BUCKET_FILL, WARPED_BLEND_FILL.get())
                    .sound(SoundActions.BUCKET_EMPTY, WARPED_BLEND_EMPTY.get()))
    );

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> WARPED_BLEND =
            FLUIDS.register("warped_blend", () -> new BaseFlowingFluid.Source(warpedBlendProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_WARPED_BLEND =
            FLUIDS.register("flowing_warped_blend", () -> new BaseFlowingFluid.Flowing(warpedBlendProperties()));

    public static final DeferredBlock<LiquidBlock> WARPED_BLEND_BLOCK = BLOCKS.register(
            "warped_blend",
            () -> new LiquidBlock(WARPED_BLEND.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable())
    );

    public static final DeferredItem<BucketItem> WARPED_BLEND_BUCKET = ITEMS.register(
            "warped_blend_bucket",
            () -> new BucketItem(WARPED_BLEND.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1))
    );

    private ModFluids() {}

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
        FLUID_TYPES.register(modBus);
        FLUIDS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }

    private static BaseFlowingFluid.Properties warpedBlendProperties() {
        return new BaseFlowingFluid.Properties(WARPED_BLEND_TYPE, WARPED_BLEND, FLOWING_WARPED_BLEND)
                .levelDecreasePerBlock(2)
                .tickRate(25)
                .slopeFindDistance(3)
                .explosionResistance(100.0F)
                .block(WARPED_BLEND_BLOCK)
                .bucket(WARPED_BLEND_BUCKET);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, name)));
    }
}
