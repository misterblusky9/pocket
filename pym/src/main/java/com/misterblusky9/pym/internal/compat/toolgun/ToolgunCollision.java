package com.misterblusky9.pym.internal.compat.toolgun;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.nbt.CompoundTag;

public final class ToolgunCollision {
    private static final String DISABLED_KEY = "AstDisableStructureCollision";

    public static boolean disabled(ServerSubLevel subLevel) {
        if (subLevel == null) return false;
        CompoundTag tag = subLevel.getUserDataTag();
        return tag != null && tag.getBoolean(DISABLED_KEY);
    }

    private ToolgunCollision() {}
}
