package com.misterblusky9.pocket.mixin.simulated;

import com.misterblusky9.pocket.compat.Hats;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.misterblusky9.pocket.compat.simulated.WeldMergeMigration;
import com.misterblusky9.pym.api.Detached;
import com.misterblusky9.pym.api.Hosted;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.util.SimAssemblyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = SimAssemblyHelper.class, remap = false)
public abstract class SlimeWeldDisassemblyMixin {
    @WrapMethod(method = "disassembleSubLevel")
    private static void pocket$preserveHotGlueOnMerge(
            Level level, SubLevel source, BlockPos sourceAnchor, BlockPos destinationAnchor,
            Rotation rotation, boolean playSound, Operation<Void> original) {
        if (Hats.isHat(source) && !pocket$sameBuild(source, Sable.HELPER.getContaining(level, destinationAnchor))) return;
        WeldMergeMigration.Move move = WeldMergeMigration.begin(
                level, source, sourceAnchor, destinationAnchor, rotation);
        boolean completed = false;
        try {
            original.call(level, source, sourceAnchor, destinationAnchor, rotation, playSound);
            completed = true;
        } finally {
            WeldMergeMigration.finish(move, completed);
        }
    }

    @Unique
    private static boolean pocket$sameBuild(SubLevel source, SubLevel target) {
        SubLevel top = pocket$top(source);
        return top != null && top == pocket$top(target);
    }

    @Unique
    private static SubLevel pocket$top(SubLevel subLevel) {
        if (!(subLevel instanceof ServerSubLevel server)) return null;
        ServerSubLevel root = Hosted.rootOf(server);
        if (root != null) return root;
        for (ServerSubLevel parent = Detached.parent(server); parent != null; parent = Detached.parent(parent)) server = parent;
        return server;
    }
}
