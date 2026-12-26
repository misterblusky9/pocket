package com.misterblusky9.pocket;

import com.misterblusky9.pocket.config.DeviceRanges;
import com.misterblusky9.pocket.compat.photomancy.PhotomancyCompat;
import com.misterblusky9.pocket.block.ModBlockEntities;
import com.misterblusky9.pocket.block.ModBlocks;
import com.misterblusky9.pocket.block.SubspaceRecyclerBlockEntity;
import com.misterblusky9.pocket.create.PocketContraptionTypes;
import com.misterblusky9.pocket.create.PocketCreateIntegration;
import com.misterblusky9.pocket.entity.ModEntities;
import com.misterblusky9.pocket.entity.ScaledRespawn;
import com.misterblusky9.pocket.item.HeldInteractionPriority;
import com.misterblusky9.pocket.item.ModCreativeTabs;
import com.misterblusky9.pocket.item.ModItems;
import com.misterblusky9.pocket.network.HelmBearingNetwork;
import com.misterblusky9.pocket.network.PocketNetwork;
import com.misterblusky9.pocket.pocket.CannonDeploymentQueue;
import com.misterblusky9.pocket.pocket.PocketedSubLevelEvents;
import com.misterblusky9.pocket.scale.PocketPymIntegration;
import com.misterblusky9.pym.api.Pym;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(PocketSized.MOD_ID)
public final class PocketSized {
    public static final String MOD_ID = "pocket";
    public static final String MOD_NAME = "Create: Pocket Sized";

    public PocketSized(IEventBus modBus, ModContainer modContainer) {
        if (!Pym.entities().pehkuiAvailable()) {
            throw new IllegalStateException("Create: Pocket Sized requires Pym with a working Pehkui backend");
        }

        DeviceRanges.register(modBus, modContainer);
        modBus.addListener(PocketContraptionTypes::register);

        PocketPymIntegration.register();
        if (ModList.get().isLoaded("sable_schematic_api")) PhotomancyCompat.register();

        ScaledRespawn.registerRespawnTicket();

        ModBlocks.BLOCKS.register(modBus);
        com.misterblusky9.pocket.legacy.LegacyRegistry.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        modBus.addListener(SubspaceRecyclerBlockEntity::registerCapabilities);
        ModItems.ARMOR_MATERIALS.register(modBus);
        ModItems.ITEMS.register(modBus);
        com.misterblusky9.pocket.fluid.ModFluids.register(modBus);
        com.misterblusky9.pocket.sound.ModSounds.SOUNDS.register(modBus);
        com.misterblusky9.pocket.item.PocketRecovery.register();
        com.misterblusky9.pocket.item.ModDataComponents.COMPONENTS.register(modBus);
        com.misterblusky9.pocket.item.CompressionGunTank.COMPONENTS.register(modBus);
        modBus.addListener(com.misterblusky9.pocket.item.CompressionGunTank::registerCapabilities);
        modBus.addListener(com.misterblusky9.pocket.block.SubspaceCompressorCoreBlockEntity::registerCapabilities);
        ModEntities.ENTITIES.register(modBus);
        com.misterblusky9.pocket.effect.ModEffects.EFFECTS.register(modBus);
        com.misterblusky9.pocket.effect.ModAttributes.ATTRIBUTES.register(modBus);
        com.misterblusky9.pocket.effect.WarpedOilResize.ATTACHMENTS.register(modBus);
        modBus.addListener(com.misterblusky9.pocket.effect.ModAttributes::addToPlayers);
        com.misterblusky9.pocket.particle.ModParticles.PARTICLE_TYPES.register(modBus);
        modBus.addListener(ModEntities::registerAttributes);
        ModCreativeTabs.TABS.register(modBus);
        com.misterblusky9.pocket.advancement.HauntedCompressionGunTrigger.TRIGGERS.register(modBus);
        PocketCreateIntegration.register(modBus);
        modBus.addListener(com.misterblusky9.pocket.block.BlueprintEncasing::register);
        modBus.addListener(com.misterblusky9.pocket.block.ShrinkrayEncasing::register);

        modBus.addListener(PocketNetwork::register);
        modBus.addListener(HelmBearingNetwork::register);

        NeoForge.EVENT_BUS.addListener(HeldInteractionPriority::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(HeldInteractionPriority::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(HeldInteractionPriority::onEntityInteractSpecific);
        NeoForge.EVENT_BUS.addListener(PocketedSubLevelEvents::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.item.CaseStandUse::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.build.CarriedBuilds::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.build.CarriedBuilds::onServerTick);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.build.CarriedBuilds::onLevelSave);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.build.CarriedBuilds::onServerStopping);
        NeoForge.EVENT_BUS.addListener(CannonDeploymentQueue::onServerTick);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.effect.PlayerScaleTimer::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.effect.WarpedOilResize::onEntityTick);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGH, com.misterblusky9.pocket.effect.PlayerScaleTimer::onBreathe);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.effect.PlayerScaleTimer::onLoggedOut);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.effect.PlayerScaleTimer::onServerStopped);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.block.FacadeAlignment::onServerTick);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.block.FacadeAlignment::onServerStopped);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.compression.CompressionSessions::onServerTick);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.compression.EntityCompressionSessions::onServerTick);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.item.ScaleToolModifier::onLoggedOut);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.item.PocketCommands::register);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.legacy.LegacyHatScan::onLogin);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.legacy.LegacyHatScan::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.legacy.LegacyHatScan::onContainerOpen);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.legacy.LegacyHatScan::onJoin);
        NeoForge.EVENT_BUS.addListener(com.misterblusky9.pocket.legacy.LegacyHatScan::onServerTick);
    }
}
