package com.misterblusky9.pocket.fluid;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.item.WarpedOilBottleItem;
import com.misterblusky9.pocket.item.WarpedPulpItem;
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
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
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

    public static final DeferredHolder<SoundEvent, SoundEvent> WARPED_OIL_FILL = sound("fluid.warped_oil.fill");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARPED_OIL_EMPTY = sound("fluid.warped_oil.empty");

    public static final DeferredHolder<FluidType, FluidType> WARPED_OIL_TYPE = FLUID_TYPES.register(
            "warped_oil",
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("fluid.pocket.warped_oil")
                    .viscosity(1500)
                    .density(1400)
                    .lightLevel(OilLogging.LIGHT)
                    .fallDistanceModifier(0.0F)
                    .supportsBoating(true)
                    .sound(SoundActions.BUCKET_FILL, WARPED_OIL_FILL.get())
                    .sound(SoundActions.BUCKET_EMPTY, WARPED_OIL_EMPTY.get()))
    );

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> WARPED_OIL =
            FLUIDS.register("warped_oil", () -> new BaseFlowingFluid.Source(warpedOilProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_WARPED_OIL =
            FLUIDS.register("flowing_warped_oil", () -> new BaseFlowingFluid.Flowing(warpedOilProperties()));

    public static final DeferredBlock<LiquidBlock> WARPED_OIL_BLOCK = BLOCKS.register(
            "warped_oil",
            () -> new LiquidBlock(WARPED_OIL.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable()
                    .lightLevel(state -> OilLogging.LIGHT)
                    .emissiveRendering((state, level, pos) -> true))
    );

    public static final DeferredItem<BucketItem> WARPED_OIL_BUCKET = ITEMS.register(
            "warped_oil_bucket",
            () -> new BucketItem(WARPED_OIL.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1))
    );

    public static final DeferredItem<WarpedOilBottleItem> WARPED_OIL_BOTTLE = ITEMS.register(
            "warped_oil_bottle",
            () -> new WarpedOilBottleItem(new Item.Properties().craftRemainder(Items.GLASS_BOTTLE).stacksTo(16))
    );

    public static final DeferredItem<WarpedPulpItem> WARPED_PULP = ITEMS.register(
            "warped_pulp",
            () -> new WarpedPulpItem(new Item.Properties().food(WarpedPulpItem.FOOD))
    );

    private ModFluids() {}

    public static void register(IEventBus modBus) {
        SOUNDS.addAlias(id("fluid.warped_blend.fill"), id("fluid.warped_oil.fill"));
        SOUNDS.addAlias(id("fluid.warped_blend.empty"), id("fluid.warped_oil.empty"));
        FLUID_TYPES.addAlias(id("warped_blend"), id("warped_oil"));
        FLUIDS.addAlias(id("warped_blend"), id("warped_oil"));
        FLUIDS.addAlias(id("flowing_warped_blend"), id("flowing_warped_oil"));
        BLOCKS.addAlias(id("warped_blend"), id("warped_oil"));
        ITEMS.addAlias(id("warped_blend_bucket"), id("warped_oil_bucket"));
        SOUNDS.register(modBus);
        FLUID_TYPES.register(modBus);
        FLUIDS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(OilLogging::refreshFluidStates));
    }

    private static BaseFlowingFluid.Properties warpedOilProperties() {
        return new BaseFlowingFluid.Properties(WARPED_OIL_TYPE, WARPED_OIL, FLOWING_WARPED_OIL)
                .levelDecreasePerBlock(2)
                .tickRate(25)
                .slopeFindDistance(3)
                .explosionResistance(100.0F)
                .block(WARPED_OIL_BLOCK)
                .bucket(WARPED_OIL_BUCKET);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, path);
    }
}
