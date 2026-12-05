package com.misterblusky9.pym.api;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public record ResizeResult(Status status, double scale, @Nullable String message, @Nullable UUID offender) {
    public enum Status {
        ACCEPTED,
        INVALID_SCALE,
        UNAVAILABLE,
        OUT_OF_BOUNDS,
        @Deprecated(forRemoval = false)
        LIMITED,
        @Deprecated(forRemoval = false)
        UNCONFIRMED,
        BLOCKED
    }

    public ResizeResult(Status status, double scale, @Nullable String message) {
        this(status, scale, message, null);
    }

    public boolean accepted() {
        return this.status == Status.ACCEPTED;
    }

    public static ResizeResult accepted(double scale) {
        return new ResizeResult(Status.ACCEPTED, scale, null);
    }

    public static ResizeResult refused(Status status) {
        return new ResizeResult(status, Double.NaN, null);
    }

    public static ResizeResult refused(Status status, @Nullable String message) {
        return new ResizeResult(status, Double.NaN, message);
    }

    public ResizeResult blaming(@Nullable UUID subLevel) {
        return new ResizeResult(this.status, this.scale, this.message, subLevel);
    }

    public Component describeComponent() {
        return this.message == null
                ? Component.literal(this.status.name())
                : Component.literal(this.status.name() + ": ").append(RefusalText.component(this.message));
    }

    public String describe() {
        return describeComponent().getString();
    }
}
