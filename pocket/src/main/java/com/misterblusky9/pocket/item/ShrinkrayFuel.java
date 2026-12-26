package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.fluid.ModFluids;
import com.misterblusky9.pym.api.ScaleBounds;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

public enum ShrinkrayFuel {
    LEVITITE_BLEND("pocket.tooltip.levitite", 0x46C8BE, null),
    WARPED_OIL("pocket.tooltip.warped_oil", 0x1A8F96, new ScaleBounds(1.0D / 8.0D, 1.0D));

    private final String tooltip;
    private final int barColour;
    private final @Nullable ScaleBounds limits;

    ShrinkrayFuel(String tooltip, int barColour, @Nullable ScaleBounds limits) {
        this.tooltip = tooltip;
        this.barColour = barColour;
        this.limits = limits;
    }

    public static @Nullable ShrinkrayFuel of(@Nullable FluidStack fluid) {
        if (fluid == null || fluid.isEmpty()) return null;
        for (ShrinkrayFuel fuel : values()) {
            Fluid burnt = fuel.fluid();
            if (burnt != Fluids.EMPTY && fluid.getFluid().isSame(burnt)) return fuel;
        }
        return null;
    }

    public static boolean accepts(@Nullable FluidStack fluid) {
        return of(fluid) != null;
    }

    public Fluid fluid() {
        return this == WARPED_OIL ? ModFluids.WARPED_OIL.get() : CompressionGunTank.levitite();
    }

    public String tooltip() {
        return this.tooltip;
    }

    public int barColour() {
        return this.barColour;
    }

    public boolean limited() {
        return this.limits != null;
    }

    public double clamp(double scale) {
        return this.limits == null ? scale : this.limits.clamp(scale);
    }

    public ScaleBounds within(ScaleBounds device) {
        return this.limits == null ? device : new ScaleBounds(clamp(device.min()), clamp(device.max()));
    }

    public static double heading(double current, double wanted, double reachable) {
        int towards = side(current, reachable);
        return towards == 0 || towards == side(current, wanted) ? reachable : current;
    }

    private static int side(double from, double to) {
        return ScaleBounds.same(from, to) ? 0 : Double.compare(to, from) > 0 ? 1 : -1;
    }
}
