package com.uxplima.playerhider.domain;

import java.util.Objects;

public record HidePolicy(WorldFilter worlds, Cooldown cooldown) {

    public HidePolicy {
        Objects.requireNonNull(worlds, "worlds");
        Objects.requireNonNull(cooldown, "cooldown");
    }

    public VisibilityState effectiveIn(VisibilityState stored, String world) {
        Objects.requireNonNull(stored, "stored");
        Objects.requireNonNull(world, "world");
        return worlds.allows(world) ? stored : VisibilityState.ALL;
    }
}
