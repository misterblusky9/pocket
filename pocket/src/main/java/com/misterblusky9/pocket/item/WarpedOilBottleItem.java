package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.effect.WarpedOilResize;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

public class WarpedOilBottleItem extends Item {
    private static final int DRINK_TICKS = 32;
    private static final int NAUSEA_TICKS = 200;

    public WarpedOilBottleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        WarpedOilResize.drink(entity);
        if (!level.isClientSide()) entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_TICKS));
        stack.consume(1, entity);
        if (!(entity instanceof Player player) || player.hasInfiniteMaterials()) return stack;
        ItemStack glass = new ItemStack(Items.GLASS_BOTTLE);
        if (stack.isEmpty()) return glass;
        if (!player.getInventory().add(glass)) player.drop(glass, false);
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return DRINK_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }
}
