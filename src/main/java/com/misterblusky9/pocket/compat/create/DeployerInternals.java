package com.misterblusky9.pocket.compat.create;

import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;

import java.lang.reflect.Field;

public final class DeployerInternals {
    private static Field mode;
    private static Field state;

    public static boolean using(DeployerBlockEntity deployer) {
        return "USE".equals(mode(deployer));
    }

    public static boolean punching(DeployerBlockEntity deployer) {
        return "PUNCH".equals(mode(deployer));
    }

    public static boolean waiting(DeployerBlockEntity deployer) {
        try {
            if (state == null) state = field("state");
            return state.get(deployer) instanceof Enum<?> value && value.name().equals("WAITING");
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static String mode(DeployerBlockEntity deployer) {
        try {
            if (mode == null) mode = field("mode");
            return mode.get(deployer) instanceof Enum<?> value ? value.name() : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Field field(String name) throws NoSuchFieldException {
        Field field = DeployerBlockEntity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private DeployerInternals() {}
}
