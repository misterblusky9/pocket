package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.config.DeviceRanges;
import com.misterblusky9.pym.api.ScaleBounds;

import com.misterblusky9.pocket.client.CompressionGunRenderHandler;
import com.misterblusky9.pocket.client.CompressionGunRenderer;
import com.misterblusky9.pocket.compression.CompressionSessions;
import com.misterblusky9.pocket.compression.CompressionTargeting;
import com.misterblusky9.pocket.compression.ShrinkSturdy;
import com.misterblusky9.pocket.compression.EntityCompressionSessions;
import com.misterblusky9.pocket.compression.EntityCompressionTargeting;
import com.misterblusky9.pocket.compression.HeldLensFeeds;
import com.misterblusky9.pocket.moon.MoonCompressionSessions;
import com.misterblusky9.pocket.moon.MoonScale;
import com.misterblusky9.pocket.moon.MoonTargeting;
import com.misterblusky9.pocket.network.CompressionBeamPayload;
import com.simibubi.create.foundation.item.CustomArmPoseItem;
import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class CompressionGunItem extends Item implements CustomArmPoseItem, PriorityInteractionItem {
    private static final double RANGE = 160.0D;

    public static final int SPIN_UP_TICKS = 32;
    public static final int SOURCE_TICKS = SPIN_UP_TICKS;
    public static final int SOURCE_IGNITE_TICKS = 8;
    public static final int SOURCE_HOLD_TICKS = 4;
    public static final int SWEEP_START_TICKS = SOURCE_TICKS + SOURCE_IGNITE_TICKS + SOURCE_HOLD_TICKS;
    public static final int SWEEP_TICKS = 20;
    public static final int CHARGE_TICKS = SWEEP_START_TICKS + SWEEP_TICKS;

    private static final String MODE_KEY = "PocketGrow";

    private static final Map<UUID, Boolean> BEAMS = new ConcurrentHashMap<>();

    private final boolean pearlescent;

    public CompressionGunItem(Properties properties, boolean pearlescent) {
        super(properties);
        this.pearlescent = pearlescent;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SimpleCustomRenderer.create(this, new CompressionGunRenderer(this.pearlescent)));
    }

    @Override
    public boolean claimsEntity(Player player, ItemStack stack, Entity target) {
        return !(target instanceof ItemFrame) && !(target instanceof ArmorStand);
    }

    @Override
    public boolean canAttackBlock(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player
    ) {
        return false;
    }

    @Override
    public boolean shouldCauseReequipAnimation(
            ItemStack oldStack,
            ItemStack newStack,
            boolean slotChanged
    ) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level,
            Player player,
            InteractionHand hand
    ) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide) CompressionGunRenderHandler.INSTANCE.dontAnimateItem(hand);

        player.startUsingItem(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            BEAMS.remove(serverPlayer.getUUID());
            CompressionGunTank.stopEngine(serverPlayer);
            if (CompressionGunTank.canFire(serverPlayer, stack)) {
                beam(serverPlayer, true, isGrowing(stack));
            }
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(
            Level level,
            LivingEntity entity,
            ItemStack stack,
            int remainingUseTicks
    ) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;

        int elapsed = getUseDuration(stack, entity) - remainingUseTicks;
        boolean growing = isGrowing(stack);

        if (!CompressionGunTank.canFire(player, stack)) {
            player.displayClientMessage(Component.translatable("pocket.message.no_power"), true);
            HeldLensFeeds.release(player);
            beam(player, false, growing);
            return;
        }

        if (!CompressionGunTank.runEngine(player, stack, player.getUsedItemHand(), elapsed)) {
            player.displayClientMessage(Component.translatable("pocket.message.no_power"), true);
            shutDown(player);
            return;
        }

        if (elapsed < CHARGE_TICKS) {
            beam(player, true, growing);
            return;
        }

        ShrinkrayFuel fuel = CompressionGunTank.fuel(stack);
        ScaleBounds limits = fuel.within(DeviceRanges.of(DeviceRanges.Device.COMPRESSION_GUN));
        double goal = growing ? limits.max() : limits.min();
        double wanted = goal;
        if (fuel.limited()) {
            ScaleBounds world = DeviceRanges.of(DeviceRanges.Device.BLOCK_SHRINKRAYS);
            wanted = growing ? world.max() : world.min();
        }
        double moonGoal = MoonScale.furthestRung(limits, growing);

        BlockHitResult lens = EntityCompressionTargeting.find(player, RANGE) == null
                ? HeldLensFeeds.aimed(player, RANGE)
                : null;
        if (lens != null) {
            EntityCompressionSessions.releaseCannon(player);
            CompressionSessions.releaseAll(player);
            MoonCompressionSessions.release(player);
            beam(player, true, growing);
            if (!HeldLensFeeds.feed(player, player.getUsedItemHand(), lens, goal, wanted, limits, fuel)) {
                player.displayClientMessage(Component.translatable("pocket.message.no_power"), true);
                shutDown(player);
            }
            return;
        }
        HeldLensFeeds.release(player);

        if (EntityCompressionSessions.renewCannon(player, goal, wanted, RANGE)) return;
        if (MoonCompressionSessions.renew(player, moonGoal)) return;
        if (CompressionSessions.renew(player, goal)) return;

        beam(player, true, growing);

        EntityCompressionTargeting.Target entityTarget =
                EntityCompressionTargeting.find(player, RANGE);
        if (entityTarget != null) {
            EntityCompressionSessions.holdCannon(
                    player, entityTarget.entity(), goal, wanted, player.getUsedItemHand());
            return;
        }

        MoonTargeting.Hit moonHit = MoonTargeting.hit(
                player,
                MoonScale.get(player.serverLevel().getServer()),
                1.0F,
                RANGE
        );
        if (moonHit != null) {
            MoonCompressionSessions.hold(player, moonGoal, player.getUsedItemHand(), moonHit, growing);
            return;
        }
        double moonRung = MoonScale.rung(player.serverLevel().getServer());
        if ((growing ? moonGoal > moonRung : moonGoal < moonRung)
                && MoonTargeting.aimedAtNonFullMoon(player, MoonScale.get(player.serverLevel().getServer()), RANGE)) {
            player.displayClientMessage(MoonTargeting.NOT_FULL_MESSAGE, true);
            return;
        }

        CompressionTargeting.Target target = CompressionTargeting.find(player, RANGE);
        if (target == null || ShrinkSturdy.at(player.level(), target.hitLocalPos())) return;

        CompressionSessions.hold(
                player,
                target.subLevel(),
                target.hitLocalPos(),
                goal,
                false,
                player.getUsedItemHand(),
                growing,
                ScaleToolModifier.propagate(player),
                limits
        );
    }

    @Override
    public void releaseUsing(
            ItemStack stack,
            Level level,
            LivingEntity entity,
            int remainingUseTicks
    ) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            shutDown(player);
            CompressionGunTank.stopEngine(player);
            BEAMS.remove(player.getUUID());
            CompressionBeamPayload.send(player, false, false);
        }
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
        if (!entity.level().isClientSide && entity instanceof ServerPlayer player) {
            shutDown(player);
            CompressionGunTank.stopEngine(player);
            BEAMS.remove(player.getUUID());
            CompressionBeamPayload.send(player, false, false);
        }
    }

    private static void shutDown(ServerPlayer player) {
        HeldLensFeeds.release(player);
        EntityCompressionSessions.releaseCannon(player);
        CompressionSessions.releaseAll(player);
        MoonCompressionSessions.release(player);
        beam(player, false, false);
    }

    private static void beam(ServerPlayer player, boolean firing, boolean growing) {
        UUID id = player.getUUID();
        Boolean current = BEAMS.get(id);
        if (firing) {
            if (current != null && current == growing) return;
            BEAMS.put(id, growing);
        } else {
            if (current == null) return;
            BEAMS.remove(id);
        }
        CompressionBeamPayload.send(player, firing, growing);
    }

    public static final float SPIN_KICK_TICKS = 3.0F;
    private static final float SPIN_KICK_SPEED = 0.24F;

    public static float spinFraction(float ticksUsing) {
        float ticks = Math.min(SPIN_UP_TICKS, Math.max(0.0F, ticksUsing));

        if (ticks < SPIN_KICK_TICKS) {
            float t = ticks / SPIN_KICK_TICKS;
            float eased = 1.0F - (1.0F - t) * (1.0F - t);
            return SPIN_KICK_SPEED * eased;
        }

        float t = (ticks - SPIN_KICK_TICKS) / (SPIN_UP_TICKS - SPIN_KICK_TICKS);
        float eased = t * (0.65F + 0.35F * t);
        return SPIN_KICK_SPEED + (1.0F - SPIN_KICK_SPEED) * eased;
    }

    public static float sweepProgress(float ticksUsing) {
        return (ticksUsing - SWEEP_START_TICKS) / SWEEP_TICKS;
    }

    public static boolean modeLocked(Player player, InteractionHand hand) {
        return player.isUsingItem()
                && player.getUsedItemHand() == hand
                && player.getTicksUsingItem() >= SPIN_UP_TICKS
                && CompressionGunTank.hasPower(player, player.getItemInHand(hand));
    }

    public static boolean isGrowing(ItemStack stack) {
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        return custom != null && custom.copyTag().getBoolean(MODE_KEY);
    }

    public static void setGrowing(ItemStack stack, boolean growing) {
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = custom == null ? new CompoundTag() : custom.copyTag();
        tag.putBoolean(MODE_KEY, growing);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public HumanoidModel.ArmPose getArmPose(
            ItemStack stack,
            AbstractClientPlayer player,
            InteractionHand hand
    ) {
        return player.swinging ? null : HumanoidModel.ArmPose.CROSSBOW_HOLD;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return CompressionGunTank.ENCHANTMENT_VALUE;
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return CompressionGunTank.isCapacity(enchantment) || super.supportsEnchantment(stack, enchantment);
    }

    @Override
    public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
        return CompressionGunTank.isCapacity(enchantment) || super.isPrimaryItemFor(stack, enchantment);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * CompressionGunTank.amount(stack) / CompressionGunTank.capacity(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return CompressionGunTank.fuel(stack).barColour();
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            List<Component> tooltip,
            TooltipFlag flag
    ) {
        tooltip.add(Component.translatable(CompressionGunTank.fuel(stack).tooltip(),
                        CompressionGunTank.isInfinite(stack) ? "∞" : CompressionGunTank.amount(stack),
                        CompressionGunTank.isInfinite(stack) ? "∞" : CompressionGunTank.capacity(stack))
                .withStyle(ChatFormatting.GRAY));
    }
}
