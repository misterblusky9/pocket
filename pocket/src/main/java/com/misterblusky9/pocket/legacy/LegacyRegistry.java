package com.misterblusky9.pocket.legacy;

import com.misterblusky9.pocket.PocketSized;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.lang.reflect.InvocationTargetException;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

public final class LegacyRegistry {
    public static final boolean SUIT_YOURSELF = ModList.get().isLoaded("suityourself");
    private static final String SY = "suityourself";

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PocketSized.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PocketSized.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PocketSized.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, PocketSized.MOD_ID);
    private static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, PocketSized.MOD_ID);

    static Supplier<BlockEntityType<LegacyHatStandBlockEntity>> standType;

    public static void adapter(String name, Class<?>[] types, Object... args) {
        if (!SUIT_YOURSELF) return;
        try {
            Class.forName("com.misterblusky9.pocket.compat.suityourself." + name).getMethod("register", types).invoke(null, args);
        } catch (ClassNotFoundException e) {
            LogUtils.getLogger().error("Pocket was built without its Suit Yourself adapter; hats and cases will not interact");
        } catch (InvocationTargetException e) {
            throw new IllegalStateException(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void register(IEventBus modBus) {
        if (SUIT_YOURSELF) alias();
        else legacy();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        ARMOR_MATERIALS.register(modBus);
    }

    private static ResourceLocation pocket(String path) {
        return ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, path);
    }

    private static ResourceLocation sy(String path) {
        return ResourceLocation.fromNamespaceAndPath(SY, path);
    }

    private static void alias() {
        BLOCKS.addAlias(pocket("hat_stand"), sy("hat_stand"));
        BLOCKS.addAlias(pocket("hatters_stand"), sy("hat_stand"));
        BLOCKS.addAlias(pocket("tall_hat_stand"), sy("tall_hat_stand"));
        BLOCKS.addAlias(pocket("pocket_dummy"), sy("hat_dummy"));
        BLOCKS.addAlias(pocket("hatters_head_tile"), sy("hat_dummy"));
        BLOCKS.addAlias(pocket("dummy_head"), sy("dummy_head"));
        BLOCKS.addAlias(pocket("dummy_wall_head"), sy("dummy_wall_head"));
        ITEMS.addAlias(pocket("hat_stand"), sy("hat_stand"));
        ITEMS.addAlias(pocket("hatters_stand"), sy("hat_stand"));
        ITEMS.addAlias(pocket("tall_hat_stand"), sy("tall_hat_stand"));
        ITEMS.addAlias(pocket("dummy_head"), sy("dummy_head"));
        ITEMS.addAlias(pocket("skull_cap"), sy("skull_cap"));
        ITEMS.addAlias(pocket("hat_sleeve"), sy("skull_cap"));
        BLOCK_ENTITIES.addAlias(pocket("hat_stand"), sy("hat_stand"));
        BLOCK_ENTITIES.addAlias(pocket("hatters_stand"), sy("hat_stand"));
        ARMOR_MATERIALS.addAlias(pocket("skull_cap"), sy("skull_cap"));
        for (String component : List.of("skin_layer", "name_egg", "headwear_layer", "hat_spin",
                "first_person_rendered", "custom_sprite"))
            COMPONENTS.addAlias(pocket(component), sy(component));
    }

    private static void legacy() {
        BlockBehaviour.Properties wood = BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion();
        DeferredHolder<Block, LegacyHatStandBlock> stand =
                BLOCKS.register("hat_stand", () -> new LegacyHatStandBlock(wood));
        DeferredHolder<Block, LegacyTallHatStandBlock> tall =
                BLOCKS.register("tall_hat_stand", () -> new LegacyTallHatStandBlock(wood));
        BLOCKS.register("pocket_dummy", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion()));
        BLOCKS.register("dummy_head", () -> new Block(BlockBehaviour.Properties.of().strength(1.0F)));
        BLOCKS.register("dummy_wall_head", () -> new Block(BlockBehaviour.Properties.of().strength(1.0F)));
        BLOCKS.addAlias(pocket("hatters_stand"), pocket("hat_stand"));
        BLOCKS.addAlias(pocket("hatters_head_tile"), pocket("pocket_dummy"));
        standType = BLOCK_ENTITIES.register("hat_stand", () -> BlockEntityType.Builder.of(LegacyHatStandBlockEntity::new,
                stand.get(), tall.get()).build(null));
        BLOCK_ENTITIES.addAlias(pocket("hatters_stand"), pocket("hat_stand"));
        ITEMS.registerSimpleItem("hat_stand");
        ITEMS.registerSimpleItem("tall_hat_stand");
        ITEMS.registerSimpleItem("dummy_head");
        ITEMS.addAlias(pocket("hatters_stand"), pocket("hat_stand"));
        DeferredHolder<ArmorMaterial, ArmorMaterial> material = ARMOR_MATERIALS.register("skull_cap", () -> {
            ArmorMaterial leather = ArmorMaterials.LEATHER.value();
            EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
            for (ArmorItem.Type type : ArmorItem.Type.values()) defense.put(type, 0);
            return new ArmorMaterial(defense, leather.enchantmentValue(), leather.equipSound(), leather.repairIngredient(),
                    List.of(new ArmorMaterial.Layer(pocket("skull_cap"))), 0.0F, 0.0F);
        });
        ITEMS.register("skull_cap", () -> new ArmorItem(material, ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1)) {
            @Override
            public ItemAttributeModifiers getDefaultAttributeModifiers() {
                return ItemAttributeModifiers.EMPTY;
            }
        });
        ITEMS.addAlias(pocket("hat_sleeve"), pocket("skull_cap"));
        integer("skin_layer");
        integer("headwear_layer");
        integer("hat_spin");
        COMPONENTS.<String>registerComponentType("name_egg", builder -> builder.persistent(Codec.STRING)
                .networkSynchronized(ByteBufCodecs.STRING_UTF8));
        COMPONENTS.<Boolean>registerComponentType("first_person_rendered", builder -> builder.persistent(Codec.BOOL)
                .networkSynchronized(ByteBufCodecs.BOOL));
        COMPONENTS.<Boolean>registerComponentType("custom_sprite", builder -> builder.persistent(Codec.BOOL)
                .networkSynchronized(ByteBufCodecs.BOOL));
    }

    private static DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> integer(String name) {
        return COMPONENTS.registerComponentType(name, builder -> builder.persistent(Codec.INT)
                .networkSynchronized(ByteBufCodecs.VAR_INT));
    }

    private LegacyRegistry() {}
}
