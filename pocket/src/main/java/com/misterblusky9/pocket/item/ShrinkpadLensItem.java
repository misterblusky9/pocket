package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.block.ShrinkpadBlock;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class ShrinkpadLensItem extends Item {
    public ShrinkpadLensItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return ShrinkpadBlock.fitLens(context);
    }
}
