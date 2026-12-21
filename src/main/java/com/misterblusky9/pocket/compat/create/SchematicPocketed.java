package com.misterblusky9.pocket.compat.create;

import com.misterblusky9.pocket.item.PocketCaseItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;


public final class SchematicPocketed {
    private static final String SUB_LEVELS = "sub_levels";
    private static final String CUSTOM_DATA = "minecraft:custom_data";
    public static void strip(CompoundTag schematic) {
        ListTag subLevels = schematic.getList(SUB_LEVELS, Tag.TAG_COMPOUND);
        for (int i = 0; i < subLevels.size(); i++) template(subLevels.getCompound(i));
        template(schematic);
    }

    private static void template(CompoundTag template) {
        ListTag blocks = template.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag block = blocks.getCompound(i);
            if (!block.contains("nbt", Tag.TAG_COMPOUND)) continue;
            stacks(block.getCompound("nbt"));
        }

        ListTag entities = template.getList("entities", Tag.TAG_COMPOUND);
        for (int i = 0; i < entities.size(); i++) stacks(entities.getCompound(i).getCompound("nbt"));
    }

    private static void stacks(Tag tag) {
        if (tag instanceof ListTag list) {
            for (Tag entry : list) stacks(entry);
            return;
        }
        if (!(tag instanceof CompoundTag compound)) return;
        if (compound.contains("id", Tag.TAG_STRING) && compound.getCompound("components").contains(CUSTOM_DATA, Tag.TAG_COMPOUND))
            stack(compound);
        for (String key : compound.getAllKeys()) stacks(compound.get(key));
    }

    private static void stack(CompoundTag stack) {
        CompoundTag components = stack.getCompound("components");
        CompoundTag data = components.getCompound(CUSTOM_DATA);
        Item container = PocketCaseItem.savedContainer(data);
        if (container != null) {
            stack.putString("id", BuiltInRegistries.ITEM.getKey(container).toString());
            stack.remove("components");
        }
    }

    private SchematicPocketed() {}
}
