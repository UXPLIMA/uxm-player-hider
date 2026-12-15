package com.uxplima.playerhider.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public record WorldFilter(Set<String> worlds) {

    public WorldFilter {
        Objects.requireNonNull(worlds, "worlds");
        worlds = worlds.stream()
                .map(name -> name.trim().toLowerCase(Locale.ROOT))
                .filter(name -> !name.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    public static WorldFilter everywhere() {
        return new WorldFilter(Set.of());
    }

    public boolean allows(String world) {
        Objects.requireNonNull(world, "world");
        return worlds.isEmpty() || worlds.contains(world.trim().toLowerCase(Locale.ROOT));
    }
}
