package com.misterblusky9.pocket.fluid;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;

public class WarpedBlendFluidType extends FluidType {
    public WarpedBlendFluidType(Properties properties) {
        super(properties);
    }

    @Override
    public boolean move(FluidState state, LivingEntity entity, Vec3 movementVector, double gravity) {
        double startY = entity.getY();
        boolean falling = entity.getDeltaMovement().y < 0.0D;
        double height = entity.getFluidTypeHeight(this);
        if (!entity.isCrouching()) {
            gravity = Math.clamp(gravity * (1.0D - height), 0.0D, gravity);
        }
        entity.moveRelative(0.02F, movementVector);
        entity.move(MoverType.SELF, entity.getDeltaMovement());
        if (height <= entity.getFluidJumpThreshold()) {
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.5D, 0.7F, 0.5D));
            entity.setDeltaMovement(entity.getFluidFallingAdjustedMovement(gravity, falling, entity.getDeltaMovement()));
        } else {
            entity.setDeltaMovement(entity.getDeltaMovement().scale(0.5D));
        }
        if (gravity != 0.0D) {
            entity.setDeltaMovement(entity.getDeltaMovement().add(0.0D, -gravity / 4.0D, 0.0D));
        }
        Vec3 motion = entity.getDeltaMovement();
        if (entity.horizontalCollision
                && entity.isFree(motion.x, motion.y + 0.6F - entity.getY() + startY, motion.z)) {
            entity.setDeltaMovement(motion.x, 0.3F, motion.z);
        }
        return true;
    }
}
