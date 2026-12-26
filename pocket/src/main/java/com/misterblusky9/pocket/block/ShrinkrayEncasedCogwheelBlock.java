package com.misterblusky9.pocket.block;

import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ShrinkrayEncasedCogwheelBlock extends EncasedCogwheelBlock {
    public ShrinkrayEncasedCogwheelBlock(Properties properties, boolean large, Supplier<Block> casing) {
        super(properties, large, casing);
    }

    @Override
    public BlockEntityType<? extends SimpleKineticBlockEntity> getBlockEntityType() {
        return isLargeCog()
                ? ModBlockEntities.SHRINKRAY_ENCASED_LARGE_COGWHEEL.get()
                : ModBlockEntities.SHRINKRAY_ENCASED_COGWHEEL.get();
    }
}
