package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.effect.WarpedOilResize;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class WarpedPulpItem extends Item {
    private static final int NAUSEA_TICKS = 200;

    public static final FoodProperties FOOD = new FoodProperties.Builder()
            .nutrition(1)
            .saturationModifier(0.1F)
            .alwaysEdible()
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_TICKS), 1.0F)
            .build();

    public WarpedPulpItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack left = super.finishUsingItem(stack, level, entity);
        WarpedOilResize.eat(entity);
        return left;
    }
}
