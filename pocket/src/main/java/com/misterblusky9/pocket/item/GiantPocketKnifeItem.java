package com.misterblusky9.pocket.item;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.SimpleTier;

public class GiantPocketKnifeItem extends PocketKnifeItem {
    public static final Tier TIER = new SimpleTier(BlockTags.INCORRECT_FOR_WOODEN_TOOL, 500,
            Tiers.WOOD.getSpeed(), Tiers.WOOD.getAttackDamageBonus(), Tiers.WOOD.getEnchantmentValue(),
            () -> Ingredient.EMPTY);

    public GiantPocketKnifeItem(Properties properties) {
        super(TIER, properties);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ability == ItemAbilities.SWORD_SWEEP || super.canPerformAction(stack, ability);
    }
}
