package com.uxplima.playerhider.application;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.playerhider.application.port.PlayerDirectory;
import com.uxplima.playerhider.application.port.VisibilityStore;
import com.uxplima.playerhider.domain.HidePolicy;
import com.uxplima.playerhider.domain.VisibilityState;
import com.uxplima.playerhider.domain.event.VisibilityEvent;
import com.uxplima.uxmlib.common.PlayerCooldowns;

public final class ChangeVisibility {

    private final VisibilityStore store;
    private final PlayerDirectory directory;
    private final ViewerVisibility viewers;
    private final PlayerCooldowns cooldowns;

    public ChangeVisibility(
            VisibilityStore store, PlayerDirectory directory, ViewerVisibility viewers, PlayerCooldowns cooldowns) {
        this.store = Objects.requireNonNull(store, "store");
        this.directory = Objects.requireNonNull(directory, "directory");
        this.viewers = Objects.requireNonNull(viewers, "viewers");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
    }

    public sealed interface Outcome {

        record Changed(VisibilityEvent.VisibilityChanged fact) implements Outcome {}

        record OnCooldown(Duration remaining) implements Outcome {}

        record WorldNotAllowed(String world) implements Outcome {}

        record Offline() implements Outcome {}
    }

    public Outcome cycle(UUID viewer, HidePolicy policy) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(policy, "policy");
        return change(viewer, policy, current(viewer).next());
    }

    public Outcome set(UUID viewer, HidePolicy policy, VisibilityState state) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(policy, "policy");
        Objects.requireNonNull(state, "state");
        return change(viewer, policy, state);
    }

    public void forget(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        cooldowns.clear(viewer);
    }

    private Outcome change(UUID viewer, HidePolicy policy, VisibilityState wanted) {
        Optional<String> world = directory.worldOf(viewer);
        if (world.isEmpty()) {
            return new Outcome.Offline();
        }
        if (!policy.worlds().allows(world.get())) {
            return new Outcome.WorldNotAllowed(world.get());
        }

        Duration wait = cooldowns.take(viewer, policy.cooldown().duration());
        if (!wait.isZero()) {
            return new Outcome.OnCooldown(wait);
        }

        VisibilityState previous = current(viewer);
        store.save(viewer, wanted);
        viewers.apply(viewer, policy);

        return new Outcome.Changed(new VisibilityEvent.VisibilityChanged(viewer, previous, wanted));
    }

    private VisibilityState current(UUID viewer) {
        return store.find(viewer).orElse(VisibilityState.ALL);
    }
}
