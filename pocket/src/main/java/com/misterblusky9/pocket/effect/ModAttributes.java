package com.misterblusky9.pocket.effect;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.neoforge.common.PercentageAttribute;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, PocketSized.MOD_ID);

    public static final DeferredHolder<Attribute, Attribute> SIZE_RETENTION = ATTRIBUTES.register("size_retention",
            () -> new PercentageAttribute("attribute.name.pocket.size_retention", 0.0D, 0.0D, 1.0D).setSyncable(true));

    public static void addToPlayers(EntityAttributeModificationEvent event) {
        if (!event.has(EntityType.PLAYER, SIZE_RETENTION)) event.add(EntityType.PLAYER, SIZE_RETENTION);
    }

    private ModAttributes() {}
}
