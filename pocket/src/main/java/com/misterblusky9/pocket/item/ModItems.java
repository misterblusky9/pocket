package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.block.ModBlocks;
import com.simibubi.create.content.equipment.armor.AllArmorMaterials;
import com.simibubi.create.content.equipment.armor.BacktankItem;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorMaterial;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PocketSized.MOD_ID);

    public static final DeferredItem<PocketCaseItem> POCKETED_SUBLEVEL = ITEMS.register(
            "pocketed_sublevel", () -> new PocketCaseItem(new Item.Properties().stacksTo(1).fireResistant())
    );

    public static final DeferredItem<EmptyBoxItem> EMPTY_BOX = ITEMS.register(
            "empty_box", () -> new EmptyBoxItem(new Item.Properties().stacksTo(16))
    );

    public static final DeferredItem<CreativePocketCaseItem> CREATIVE_POCKET_CASE = ITEMS.register(
            "creative_pocket_case", () -> new CreativePocketCaseItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC))
    );

    public static final DeferredItem<EmptyBoxItem> DISPLAY_BOTTLE = ITEMS.register(
            "display_bottle", () -> new EmptyBoxItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<EmptyBoxItem> BRASS_DISPLAY_CASE = ITEMS.register(
            "brass_display_case", () -> new EmptyBoxItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<EmptyBoxItem> BRASS_DISPLAY_PLATE = ITEMS.register(
            "brass_display_plate", () -> new EmptyBoxItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<EmptyBoxItem> ANDESITE_DISPLAY_CASE = ITEMS.register(
            "andesite_display_case", () -> new EmptyBoxItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<EmptyBoxItem> ANDESITE_DISPLAY_PLATE = ITEMS.register(
            "andesite_display_plate", () -> new EmptyBoxItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<CreativeShrinkRayItem> CREATIVE_SHRINK_RAY = ITEMS.register(
            "creative_shrink_ray", () -> new CreativeShrinkRayItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))
    );

    public static final DeferredItem<CompressionGunItem> COMPRESSION_GUN = ITEMS.register(
            "compression_gun",
            () -> new CompressionGunItem(new Item.Properties().stacksTo(1).durability(60), false)
    );

    public static final DeferredItem<CompressionGunItem> PEARLESCENT_COMPRESSION_GUN = ITEMS.register(
            "pearlescent_compression_gun",
            () -> new CompressionGunItem(new Item.Properties().stacksTo(1).durability(60).rarity(Rarity.UNCOMMON), true)
    );

    public static final DeferredItem<BlockItem> PORTABLE_SUBSPACE_COMPRESSOR = ITEMS.register(
            "portable_subspace_compressor",
            () -> new BlockItem(ModBlocks.PORTABLE_SUBSPACE_COMPRESSOR.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> SUBSPACE_RECYCLER = ITEMS.register(
            "subspace_recycler",
            () -> new BlockItem(ModBlocks.SUBSPACE_RECYCLER.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> STATIC_SUBSPACE_COMPRESSOR = ITEMS.register(
            "static_subspace_compressor",
            () -> new BlockItem(ModBlocks.STATIC_SUBSPACE_COMPRESSOR.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> SUBSPACE_COMPRESSOR_CORE = ITEMS.register(
            "subspace_compressor_core",
            () -> new BlockItem(ModBlocks.SUBSPACE_COMPRESSOR_CORE.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> PEARLESCENT_SUBSPACE_COMPRESSOR_CORE =
            ITEMS.registerSimpleBlockItem(ModBlocks.PEARLESCENT_SUBSPACE_COMPRESSOR_CORE);

    public static final DeferredItem<BlockItem> MOUNTED_COMPRESSION_CANNON_BASE =
            ITEMS.registerSimpleBlockItem(ModBlocks.MOUNTED_COMPRESSION_CANNON_BASE);

    public static final DeferredItem<BlockItem> PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BASE =
            ITEMS.registerSimpleBlockItem(ModBlocks.PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BASE);

    public static final DeferredItem<BlockItem> MOUNTED_COMPRESSION_CANNON_BARREL =
            ITEMS.registerSimpleBlockItem(ModBlocks.MOUNTED_COMPRESSION_CANNON_BARREL);

    public static final DeferredItem<BlockItem> PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BARREL =
            ITEMS.registerSimpleBlockItem(ModBlocks.PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BARREL);

    public static final DeferredItem<ShrinkpadItem> SHRINKPAD = ITEMS.register(
            "shrinkpad",
            () -> new ShrinkpadItem(ModBlocks.SHRINKPAD.get(), new Item.Properties())
    );

    public static final DeferredItem<ShrinkpadItem> PEARLESCENT_SHRINKPAD = ITEMS.register(
            "pearlescent_shrinkpad",
            () -> new ShrinkpadItem(ModBlocks.PEARLESCENT_SHRINKPAD.get(), new Item.Properties())
    );

    public static final DeferredItem<ShrinkpadLensItem> SHRINKPAD_LENS = ITEMS.register(
            "shrinkpad_lens", () -> new ShrinkpadLensItem(new Item.Properties())
    );

    public static final DeferredItem<BlockItem> SHRINKRAY_CASING = ITEMS.register(
            "shrinkray_casing",
            () -> new BlockItem(ModBlocks.SHRINKRAY_CASING.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> PEARLESCENT_SHRINKRAY_CASING = ITEMS.register(
            "pearlescent_shrinkray_casing",
            () -> new BlockItem(ModBlocks.PEARLESCENT_SHRINKRAY_CASING.get(), new Item.Properties())
    );

    public static final DeferredItem<ShrinkrayControlsItem> SHRINKRAY_CONTROLS = ITEMS.register(
            "shrinkray_controls",
            () -> new ShrinkrayControlsItem(ModBlocks.SHRINKRAY_CONTROLS.get(), new Item.Properties())
    );

    public static final DeferredItem<ShrinkrayControlsItem> PEARLESCENT_SHRINKRAY_CONTROLS = ITEMS.register(
            "pearlescent_shrinkray_controls",
            () -> new ShrinkrayControlsItem(ModBlocks.PEARLESCENT_SHRINKRAY_CONTROLS.get(), new Item.Properties())
    );

    public static final DeferredItem<SelfResizeDeviceItem> SELF_RESIZE_DEVICE = ITEMS.register(
            "self_resize_device", () -> new SelfResizeDeviceItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<CreativePscItem> CREATIVE_PSC = ITEMS.register(
            "creative_psc", () -> new CreativePscItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))
    );

    public static final DeferredItem<ColliderWandItem> COLLIDER_WAND = ITEMS.register(
            "collider_wand", () -> new ColliderWandItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<PocketKnifeItem> POCKET_KNIFE = ITEMS.register(
            "pocket_knife", () -> new PocketKnifeItem(new Item.Properties()
                    .attributes(SwordItem.createAttributes(PocketKnifeItem.TIER, 3, -2.4F)))
    );

    public static final DeferredItem<GiantPocketKnifeItem> GIANT_POCKET_KNIFE = ITEMS.register(
            "giant_pocket_knife", () -> new GiantPocketKnifeItem(new Item.Properties()
                    .attributes(SwordItem.createAttributes(GiantPocketKnifeItem.TIER, 6, -3.2F)))
    );

    public static final DeferredItem<TheMoonItem> THE_MOON =
            ITEMS.register("the_moon", () -> new TheMoonItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlockItem> SWITCH_BEARING = ITEMS.register(
            "switch_bearing",
            () -> new BlockItem(ModBlocks.SWITCH_BEARING.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> HELM_BEARING = ITEMS.register(
            "helm_bearing",
            () -> new BlockItem(ModBlocks.HELM_BEARING.get(), new Item.Properties())
    );

    public static final DeferredItem<HotGlueGunItem> GLUE_GUN = ITEMS.register(
            "glue_gun", () -> new HotGlueGunItem(new Item.Properties().stacksTo(1).durability(100))
    );

    public static final DeferredItem<MagnifyingGlassItem> MAGNIFYING_GLASS = ITEMS.register(
            "magnifying_glass", () -> new MagnifyingGlassItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<BlockItem> SWITCH_PISTON = ITEMS.register(
            "switch_piston",
            () -> new BlockItem(ModBlocks.SWITCH_PISTON.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> BLUEPRINT_CASING = ITEMS.register(
            "blueprint_casing",
            () -> new BlockItem(ModBlocks.BLUEPRINT_CASING.get(), new Item.Properties())
    );

    static {
        ITEMS.addAlias(ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "diagram_tile"), BLUEPRINT_CASING.getId());
        ITEMS.addAlias(ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "blueprint_tile"), BLUEPRINT_CASING.getId());
    }

    public static final DeferredItem<BlockItem> FLEXIBLE_COUPLING = ITEMS.register(
            "flexible_coupling",
            () -> new BlockItem(ModBlocks.FLEXIBLE_COUPLING.get(), new Item.Properties())
    );

    public static final DeferredItem<FlexibleShaftItem> FLEXIBLE_SHAFT = ITEMS.register(
            "flexible_shaft", () -> new FlexibleShaftItem(new Item.Properties())
    );

    public static final DeferredItem<BlockItem> COPYCAT_FACADE = ITEMS.register(
            "copycat_facade",
            () -> new BlockItem(ModBlocks.COPYCAT_FACADE.get(), new Item.Properties())
    );

    public static final DeferredItem<BacktankItem.BacktankBlockItem> SUBSPACE_HARNESS_PLACEABLE = ITEMS.register(
            "subspace_harness_placeable",
            () -> new BacktankItem.BacktankBlockItem(
                    ModBlocks.SUBSPACE_HARNESS.get(), ModItems.SUBSPACE_HARNESS::get, new Item.Properties())
    );

    public static final DeferredItem<BacktankItem> SUBSPACE_HARNESS = ITEMS.register(
            "subspace_harness",
            () -> new BacktankItem(
                    AllArmorMaterials.COPPER,
                    new Item.Properties(),
                    ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "subspace_harness"),
                    SUBSPACE_HARNESS_PLACEABLE)
    );

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, PocketSized.MOD_ID);

    private ModItems() {}
}
