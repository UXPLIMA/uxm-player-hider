package com.uxplima.playerhider.domain;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public enum VisibilityState {
    ALL("all"),

    IMPORTANT("important"),

    NONE("none");

    private static final List<VisibilityState> CYCLE = List.of(ALL, IMPORTANT, NONE);

    private final String id;

    VisibilityState(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public VisibilityState next() {
        int index = CYCLE.indexOf(this);
        return CYCLE.get((index + 1) % CYCLE.size());
    }

    public boolean shows(boolean targetIsImportant) {
        return switch (this) {
            case ALL -> true;
            case IMPORTANT -> targetIsImportant;
            case NONE -> false;
        };
    }

    public static List<VisibilityState> cycle() {
        return CYCLE;
    }

    public static Optional<VisibilityState> byId(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String normalised = value.trim().toLowerCase(Locale.ROOT);
        for (VisibilityState state : values()) {
            if (state.id.equals(normalised)) {
                return Optional.of(state);
            }
        }
        return Optional.empty();
    }
}
