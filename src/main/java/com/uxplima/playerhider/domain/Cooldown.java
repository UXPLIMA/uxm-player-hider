package com.uxplima.playerhider.domain;

import java.time.Duration;
import java.util.Objects;

public record Cooldown(Duration duration) {

    public Cooldown {
        Objects.requireNonNull(duration, "duration");
        if (duration.isNegative()) {
            throw new IllegalArgumentException("a cooldown must not be negative, got: " + duration);
        }
    }

    public static Cooldown none() {
        return new Cooldown(Duration.ZERO);
    }
}
