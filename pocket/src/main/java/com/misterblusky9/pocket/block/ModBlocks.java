package com.misterblusky9.pocket.block;

import com.misterblusky9.pocket.PocketSized;
import com.simibubi.create.content.decoration.encasing.CasingBlock;
import com.simibubi.create.foundation.data.SharedProperties;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, PocketSized.MOD_ID);

    public static final DeferredHolder<Block, PortableSubspaceCompressorBlock> PORTABLE_SUBSPACE_COMPRESSOR =
            BLOCKS.register(
                    "portable_subspace_compressor",
                    () -> new PortableSubspaceCompressorBlock(
                            BlockBehaviour.Properties.ofFullCopy(Blocks.ANDESITE)
                                    .sound(SoundType.NETHERITE_BLOCK)
                                    .noOcclusion()
                    )
            );

    public static final DeferredHolder<Block, SubspaceRecyclerBlock> SUBSPACE_RECYCLER =
            BLOCKS.register(
                    "subspace_recycler",
                    () -> new SubspaceRecyclerBlock(
                            BlockBehaviour.Properties.ofFullCopy(Blocks.ANDESITE)
                                    .mapColor(MapColor.METAL)
                    )
            );

    public static final DeferredHolder<Block, StaticSubspaceCompressorBlock> STATIC_SUBSPACE_COMPRESSOR =
            BLOCKS.register(
                    "static_subspace_compressor",
                    () -> new StaticSubspaceCompressorBlock(
                            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                                    .mapColor(MapColor.METAL)
                                    .noOcclusion()
                    )
            );

    private static final int LIT_LIGHT = 10;

    public static final DeferredHolder<Block, SubspaceCompressorCoreBlock> SUBSPACE_COMPRESSOR_CORE =
            BLOCKS.register(
                    "subspace_compressor_core",
                    () -> new SubspaceCompressorCoreBlock(compressorCoreProperties())
            );

    public static final DeferredHolder<Block, SubspaceCompressorCoreBlock> PEARLESCENT_SUBSPACE_COMPRESSOR_CORE =
            BLOCKS.register(
                    "pearlescent_subspace_compressor_core",
                    () -> new SubspaceCompressorCoreBlock(compressorCoreProperties())
            );

    public static final DeferredHolder<Block, MountedCompressionCannonBaseBlock> MOUNTED_COMPRESSION_CANNON_BASE =
            BLOCKS.register(
                    "mounted_compression_cannon_base",
                    () -> new MountedCompressionCannonBaseBlock(softMetalProperties())
            );

    public static final DeferredHolder<Block, MountedCompressionCannonBaseBlock> PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BASE =
            BLOCKS.register(
                    "pearlescent_mounted_compression_cannon_base",
                    () -> new MountedCompressionCannonBaseBlock(softMetalProperties())
            );

    public static final DeferredHolder<Block, MountedCompressionCannonBarrelBlock> MOUNTED_COMPRESSION_CANNON_BARREL =
            BLOCKS.register(
                    "mounted_compression_cannon_barrel",
                    () -> new MountedCompressionCannonBarrelBlock(cannonBarrelProperties())
            );

    public static final DeferredHolder<Block, MountedCompressionCannonBarrelBlock> PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BARREL =
            BLOCKS.register(
                    "pearlescent_mounted_compression_cannon_barrel",
                    () -> new MountedCompressionCannonBarrelBlock(cannonBarrelProperties())
            );

    public static final DeferredHolder<Block, ShrinkpadBlock> SHRINKPAD =
            BLOCKS.register(
                    "shrinkpad",
                    () -> new ShrinkpadBlock(shrinkpadProperties())
            );

    public static final DeferredHolder<Block, ShrinkpadBlock> PEARLESCENT_SHRINKPAD =
            BLOCKS.register(
                    "pearlescent_shrinkpad",
                    () -> new ShrinkpadBlock(shrinkpadProperties())
            );

    public static final DeferredHolder<Block, CasingBlock> SHRINKRAY_CASING =
            BLOCKS.register(
                    "shrinkray_casing",
                    () -> new CasingBlock(BlockBehaviour.Properties.ofFullCopy(com.simibubi.create.AllBlocks.COPPER_CASING.get()))
            );

    public static final DeferredHolder<Block, CasingBlock> PEARLESCENT_SHRINKRAY_CASING =
            BLOCKS.register(
                    "pearlescent_shrinkray_casing",
                    () -> new CasingBlock(BlockBehaviour.Properties.ofFullCopy(com.simibubi.create.AllBlocks.COPPER_CASING.get()))
            );

    public static final DeferredHolder<Block, ShrinkrayControlsBlock> SHRINKRAY_CONTROLS =
            BLOCKS.register(
                    "shrinkray_controls",
                    () -> new ShrinkrayControlsBlock(softMetalProperties())
            );

    public static final DeferredHolder<Block, ShrinkrayControlsBlock> PEARLESCENT_SHRINKRAY_CONTROLS =
            BLOCKS.register(
                    "pearlescent_shrinkray_controls",
                    () -> new ShrinkrayControlsBlock(softMetalProperties())
            );

    public static final DeferredHolder<Block, SwitchBearingBlock> SWITCH_BEARING =
            BLOCKS.register(
                    "switch_bearing",
                    () -> new SwitchBearingBlock(
                            BlockBehaviour.Properties.ofFullCopy(Blocks.ANDESITE)
                                    .mapColor(MapColor.PODZOL)
                                    .noOcclusion()
                    )
            );

    public static final DeferredHolder<Block, HelmBearingBlock> HELM_BEARING =
            BLOCKS.register(
                    "helm_bearing",
                    () -> new HelmBearingBlock(
                            BlockBehaviour.Properties.ofFullCopy(Blocks.ANDESITE)
                                    .mapColor(MapColor.PODZOL)
                                    .noOcclusion()
                    )
            );

    public static final DeferredHolder<Block, SwitchPistonBlock> SWITCH_PISTON =
            BLOCKS.register(
                    "switch_piston",
                    () -> new SwitchPistonBlock(
                            BlockBehaviour.Properties.ofFullCopy(Blocks.ANDESITE)
                                    .mapColor(MapColor.PODZOL)
                                    .noOcclusion()
                    )
            );

    public static final DeferredHolder<Block, CasingBlock> BLUEPRINT_CASING =
            BLOCKS.register(
                    "blueprint_casing",
                    () -> new CasingBlock(BlockBehaviour.Properties.ofFullCopy(SharedProperties.stone()).sound(SoundType.WOOD))
            );

    static {
        BLOCKS.addAlias(ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "diagram_tile"), BLUEPRINT_CASING.getId());
        BLOCKS.addAlias(ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "blueprint_tile"), BLUEPRINT_CASING.getId());
    }

    public static final DeferredHolder<Block, FlexibleCouplingBlock> FLEXIBLE_COUPLING =
            BLOCKS.register(
                    "flexible_coupling",
                    () -> new FlexibleCouplingBlock(BlockBehaviour.Properties.ofFullCopy(SharedProperties.softMetal()))
            );

    public static final DeferredHolder<Block, CopycatFacadeBlock> COPYCAT_FACADE =
            BLOCKS.register(
                    "copycat_facade",
                    () -> new CopycatFacadeBlock(
                            BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK)
                                    .noOcclusion()
                                    .mapColor(MapColor.NONE)
                                    .isValidSpawn((state, level, pos, type) -> false)
                    )
            );

    public static final DeferredHolder<Block, SubspaceHarnessBlock> SUBSPACE_HARNESS =
            BLOCKS.register(
                    "subspace_harness",
                    () -> new SubspaceHarnessBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK))
            );

    public static final DeferredHolder<Block, BlueprintEncasedShaftBlock> BLUEPRINT_ENCASED_SHAFT =
            BLOCKS.register("blueprint_encased_shaft",
                    () -> new BlueprintEncasedShaftBlock(
                            BlockBehaviour.Properties.ofFullCopy(com.simibubi.create.AllBlocks.ANDESITE_ENCASED_SHAFT.get())));

    public static final DeferredHolder<Block, BlueprintEncasedCogwheelBlock> BLUEPRINT_ENCASED_COGWHEEL =
            BLOCKS.register("blueprint_encased_cogwheel",
                    () -> new BlueprintEncasedCogwheelBlock(
                            BlockBehaviour.Properties.ofFullCopy(com.simibubi.create.AllBlocks.ANDESITE_ENCASED_COGWHEEL.get()), false));

    public static final DeferredHolder<Block, BlueprintEncasedCogwheelBlock> BLUEPRINT_ENCASED_LARGE_COGWHEEL =
            BLOCKS.register("blueprint_encased_large_cogwheel",
                    () -> new BlueprintEncasedCogwheelBlock(
                            BlockBehaviour.Properties.ofFullCopy(com.simibubi.create.AllBlocks.ANDESITE_ENCASED_LARGE_COGWHEEL.get()), true));

    public static final DeferredHolder<Block, ShrinkrayEncasedShaftBlock> SHRINKRAY_ENCASED_SHAFT =
            BLOCKS.register("shrinkray_encased_shaft",
                    () -> new ShrinkrayEncasedShaftBlock(encasedProperties(), SHRINKRAY_CASING::get));

    public static final DeferredHolder<Block, ShrinkrayEncasedCogwheelBlock> SHRINKRAY_ENCASED_COGWHEEL =
            BLOCKS.register("shrinkray_encased_cogwheel",
                    () -> new ShrinkrayEncasedCogwheelBlock(encasedProperties(), false, SHRINKRAY_CASING::get));

    public static final DeferredHolder<Block, ShrinkrayEncasedCogwheelBlock> SHRINKRAY_ENCASED_LARGE_COGWHEEL =
            BLOCKS.register("shrinkray_encased_large_cogwheel",
                    () -> new ShrinkrayEncasedCogwheelBlock(encasedProperties(), true, SHRINKRAY_CASING::get));

    public static final DeferredHolder<Block, ShrinkrayEncasedShaftBlock> PEARLESCENT_SHRINKRAY_ENCASED_SHAFT =
            BLOCKS.register("pearlescent_shrinkray_encased_shaft",
                    () -> new ShrinkrayEncasedShaftBlock(encasedProperties(), PEARLESCENT_SHRINKRAY_CASING::get));

    public static final DeferredHolder<Block, ShrinkrayEncasedCogwheelBlock> PEARLESCENT_SHRINKRAY_ENCASED_COGWHEEL =
            BLOCKS.register("pearlescent_shrinkray_encased_cogwheel",
                    () -> new ShrinkrayEncasedCogwheelBlock(encasedProperties(), false, PEARLESCENT_SHRINKRAY_CASING::get));

    public static final DeferredHolder<Block, ShrinkrayEncasedCogwheelBlock> PEARLESCENT_SHRINKRAY_ENCASED_LARGE_COGWHEEL =
            BLOCKS.register("pearlescent_shrinkray_encased_large_cogwheel",
                    () -> new ShrinkrayEncasedCogwheelBlock(encasedProperties(), true, PEARLESCENT_SHRINKRAY_CASING::get));

    public static final DeferredHolder<Block, ShrinkrayEncasedPipeBlock> SHRINKRAY_ENCASED_FLUID_PIPE =
            BLOCKS.register("shrinkray_encased_fluid_pipe",
                    () -> new ShrinkrayEncasedPipeBlock(encasedProperties(), SHRINKRAY_CASING::get));

    public static final DeferredHolder<Block, ShrinkrayEncasedPipeBlock> PEARLESCENT_SHRINKRAY_ENCASED_FLUID_PIPE =
            BLOCKS.register("pearlescent_shrinkray_encased_fluid_pipe",
                    () -> new ShrinkrayEncasedPipeBlock(encasedProperties(), PEARLESCENT_SHRINKRAY_CASING::get));

    private static BlockBehaviour.Properties softMetalProperties() {
        return BlockBehaviour.Properties.ofFullCopy(SharedProperties.softMetal())
                .noOcclusion();
    }

    private static BlockBehaviour.Properties compressorCoreProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                .mapColor(MapColor.METAL)
                .noOcclusion()
                .lightLevel(state -> state.getValue(MountedCompressionCannonBarrelBlock.GLOW)
                        == MountedCompressionCannonBarrelBlock.Glow.OFF ? 0 : LIT_LIGHT);
    }

    private static BlockBehaviour.Properties cannonBarrelProperties() {
        return softMetalProperties()
                .lightLevel(state -> state.getValue(MountedCompressionCannonBarrelBlock.NOSE)
                        && state.getValue(MountedCompressionCannonBarrelBlock.GLOW)
                        != MountedCompressionCannonBarrelBlock.Glow.OFF ? LIT_LIGHT : 0);
    }

    private static BlockBehaviour.Properties shrinkpadProperties() {
        return softMetalProperties()
                .lightLevel(state -> state.getValue(ShrinkpadBlock.LIT) ? LIT_LIGHT : 0)
                .isViewBlocking((state, level, pos) -> true)
                .isSuffocating((state, level, pos) -> true)
                .isRedstoneConductor((state, level, pos) -> true);
    }

    private static BlockBehaviour.Properties encasedProperties() {
        return BlockBehaviour.Properties.ofFullCopy(com.simibubi.create.AllBlocks.COPPER_CASING.get())
                .noOcclusion();
    }

    private ModBlocks() {}
}
