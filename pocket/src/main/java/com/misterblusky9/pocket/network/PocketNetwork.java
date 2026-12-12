package com.misterblusky9.pocket.network;

import com.misterblusky9.pocket.item.CompressionGunItem;
import com.misterblusky9.pocket.item.CreativeShrinkRayItem;
import com.misterblusky9.pocket.item.MagnifyingGlassItem;
import com.misterblusky9.pocket.item.PersonalCompressors;
import com.misterblusky9.pocket.item.SelfResizeDeviceItem;
import com.misterblusky9.pocket.item.ScaleToolModifier;
import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pocket.item.ScaleSelectingItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class PocketNetwork {
    private static com.misterblusky9.pocket.block.ShrinkrayControlsBlockEntity controlsInReach(
            net.minecraft.world.entity.player.Player player, net.minecraft.core.BlockPos pos
    ) {
        if (!(player instanceof ServerPlayer server) || server.isSpectator()) return null;
        net.minecraft.world.level.Level level = server.level();
        if (!level.isLoaded(pos)) return null;
        double reach = server.blockInteractionRange() + 2.0D;
        if (dev.ryanhcode.sable.Sable.HELPER.distanceSquaredWithSubLevels(level, server.getEyePosition(),
                net.minecraft.world.phys.Vec3.atCenterOf(pos)) > reach * reach) return null;
        return level.getBlockEntity(pos) instanceof com.misterblusky9.pocket.block.ShrinkrayControlsBlockEntity controls
                ? controls
                : null;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("30");
        registrar.playToClient(
                ScaleTimerSyncPayload.TYPE,
                ScaleTimerSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    com.misterblusky9.pocket.effect.PlayerScaleTimer.acceptOwned(payload.owned());
                    com.misterblusky9.pocket.client.ScaleTimerEffectClient.paused(payload.pausedTicks());
                })
        );
        registrar.playToClient(
                CompressionSyncPayload.TYPE,
                CompressionSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.misterblusky9.pocket.client.CompressionClientHooks.accept(payload)
                )
        );
        registrar.playToClient(
                ResizeSoundPayload.TYPE,
                ResizeSoundPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.misterblusky9.pocket.client.sound.ResizeSounds.actor(payload.actorId(), payload.growing(), payload.stepFrom(), payload.stepTo())
                )
        );
        registrar.playToClient(
                CompressionBeamPayload.TYPE,
                CompressionBeamPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.misterblusky9.pocket.client.CompressionClientHooks.acceptBeam(payload)
                )
        );
        registrar.playToClient(
                EntityCompressionGlowPayload.TYPE,
                EntityCompressionGlowPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.misterblusky9.pocket.client.ShrinkRayHoverOutline.compressionGlow(
                                payload.entityId(), payload.growing(), payload.ticks())
                )
        );
        registrar.playToClient(
                ShrinkRayBeamColourPayload.TYPE,
                ShrinkRayBeamColourPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.misterblusky9.pocket.client.PocketBeamColours.push(payload.colour(), payload.target(), payload.shooter())
                )
        );
        registrar.playToClient(
                ScaleRefusalPayload.TYPE,
                ScaleRefusalPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.misterblusky9.pocket.client.ScaleRefusalOutline.show(payload.subLevel())
                )
        );
        registrar.playToServer(
                MagnifyingGlassPayload.TYPE,
                MagnifyingGlassPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        MagnifyingGlassItem.setRaised(context.player(), payload.zoomed()))
        );
        registrar.playToServer(
                CompressionGunSettingsPayload.TYPE,
                CompressionGunSettingsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ItemStack stack = context.player().getItemInHand(payload.hand());
                    if (!(stack.getItem() instanceof CompressionGunItem)) return;

                    if (!CompressionGunItem.modeLocked(context.player(), payload.hand())) {
                        CompressionGunItem.setGrowing(stack, payload.growing());
                    }
                })
        );
        registrar.playToClient(
                CrossScaleWeldListPayload.TYPE,
                CrossScaleWeldListPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.misterblusky9.pocket.compat.simulated.CrossScaleWelds
                                .acceptClientWelds(payload.welds()))
        );
        registrar.playToServer(
                CrossScaleWeldPayload.TYPE,
                CrossScaleWeldPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        payload.handle(player);
                    }
                })
        );
        registrar.playToServer(
                SlimeWeldMergePayload.TYPE,
                SlimeWeldMergePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        payload.handle(player);
                    }
                })
        );
        registrar.playToServer(
                HotGluePunchPayload.TYPE,
                HotGluePunchPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        payload.handle(player);
                    }
                })
        );
        registrar.playToServer(
                PocketKnifeAssemblePayload.TYPE,
                PocketKnifeAssemblePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        payload.handle(player);
                    }
                })
        );
        registrar.playToServer(
                PocketKnifeCutPayload.TYPE,
                PocketKnifeCutPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        payload.handle(player);
                    }
                })
        );
        registrar.playToServer(
                CannonExpansionPayload.TYPE,
                CannonExpansionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ItemStack cannon = context.player().getItemInHand(payload.hand());

                    if (cannon.getItem() instanceof com.simibubi.create.content.equipment.potatoCannon.PotatoCannonItem) {
                        com.misterblusky9.pocket.pocket.CannonExpansionMode.set(cannon, payload.mode());
                    }
                })
        );
        registrar.playToServer(
                ShrinkRayScalePayload.TYPE,
                ShrinkRayScalePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ItemStack stack = context.player().getItemInHand(payload.hand());
                    if (stack.getItem() instanceof ScaleSelectingItem tool
                            && tool.permitsSelection(stack, context.player(), payload.scale())) {
                        tool.select(stack, payload.scale());
                    }
                })
        );
        registrar.playToServer(
                PersonalCompressorUsePayload.TYPE,
                PersonalCompressorUsePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
                    ItemStack stack = PersonalCompressors.find(player);
                    if (stack == null || player.getCooldowns().isOnCooldown(stack.getItem())) return;
                    SelfResizeDeviceItem.activate(player, stack);
                })
        );
        registrar.playToServer(
                ShrinkrayControlsScrollPayload.TYPE,
                ShrinkrayControlsScrollPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    var controls = controlsInReach(context.player(), payload.pos());
                    if (controls != null) {
                        controls.scroll(Integer.signum(payload.steps()) * Math.min(Math.abs(payload.steps()), 8));
                    }
                })
        );
        registrar.playToClient(
                ShrinkrayControlsPlacedPayload.TYPE,
                ShrinkrayControlsPlacedPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.misterblusky9.pocket.client.ShrinkrayControlsLinking.flush(payload.pos()))
        );
        registrar.playToServer(
                ShrinkrayControlsLinkPayload.TYPE,
                ShrinkrayControlsLinkPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    var controls = controlsInReach(context.player(), payload.pos());
                    if (controls != null) controls.setLinks(payload.targets());
                })
        );
        registrar.playToServer(
                ShrinkrayControlsSelectPayload.TYPE,
                ShrinkrayControlsSelectPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    var controls = controlsInReach(context.player(), payload.pos());
                    if (controls == null) return;
                    controls.setTargeting(CreativeShrinkRayItem.TargetingMode.byId(payload.targetingMode()));
                    if (com.misterblusky9.pocket.block.ShrinkrayControlsBlockEntity.range().contains(payload.scale())) {
                        controls.select(payload.scale());
                    }
                })
        );
        registrar.playToServer(
                PersonalCompressorScalePayload.TYPE,
                PersonalCompressorScalePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ItemStack stack = PersonalCompressors.find(context.player());
                    if (stack != null && stack.getItem() instanceof ScaleSelectingItem tool
                            && tool.permitsSelection(stack, context.player(), payload.scale())) {
                        tool.select(stack, payload.scale());
                    }
                })
        );
        registrar.playBidirectional(
                PersonalLockPayload.TYPE,
                PersonalLockPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.flow().isServerbound()) {
                        if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                            com.misterblusky9.pocket.compression.PersonalLock.set(player, payload.unlocked());
                        }
                    } else {
                        com.misterblusky9.pocket.compression.PersonalLock.setClient(payload.unlocked());
                    }
                })
        );
        registrar.playToServer(
                ShrinkRaySettingsPayload.TYPE,
                ShrinkRaySettingsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ItemStack stack = context.player().getItemInHand(payload.hand());
                    if (!(stack.getItem() instanceof CreativeShrinkRayItem ray)) return;
                    CreativeShrinkRayItem.TargetingMode mode =
                            CreativeShrinkRayItem.TargetingMode.byId(payload.targetingMode());
                    double scale = payload.scale();
                    if (!ScaleBounds.isValid(scale)) return;

                    CreativeShrinkRayItem.setTargetingMode(stack, mode);
                    ray.select(stack, scale);
                })
        );
        registrar.playToServer(
                ScaleToolModifierPayload.TYPE,
                ScaleToolModifierPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ScaleToolModifier.set(context.player(), payload.targetOnly(), payload.follow())
                )
        );
        registrar.playToServer(
                FacadeAlignmentPayload.TYPE,
                FacadeAlignmentPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        payload.handle(player);
                    }
                })
        );
        registrar.playToClient(
                FacadeAlignmentSyncPayload.TYPE,
                FacadeAlignmentSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.misterblusky9.pocket.client.CopycatFacadeFrames.acceptAlignment(
                                payload.craft(), payload.offset())
                )
        );
        registrar.playToServer(
                CaseClonePayload.TYPE,
                CaseClonePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) payload.handle(player);
                })
        );
        registrar.playToServer(
                CaseCloneDiscardPayload.TYPE,
                CaseCloneDiscardPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) CaseClonePayload.discard(player, payload.token());
                })
        );
        registrar.playToClient(
                CaseClonedPayload.TYPE,
                CaseClonedPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.misterblusky9.pocket.client.CaseCloning.accept(payload.stack())
                )
        );
        registrar.playToServer(
                HatCasePlacePayload.TYPE,
                HatCasePlacePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        payload.handle(player);
                    }
                })
        );
        registrar.playToServer(
                BuildMirrorRequestPayload.TYPE,
                BuildMirrorRequestPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        payload.handle(player);
                    }
                })
        );
        registrar.playToClient(
                BuildMirrorPayload.TYPE,
                BuildMirrorPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.misterblusky9.pocket.client.BuildMirrors.accept(payload)
                )
        );
    }

    private PocketNetwork() {}
}
