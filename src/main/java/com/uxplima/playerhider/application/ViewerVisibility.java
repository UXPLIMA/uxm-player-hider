package com.uxplima.playerhider.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.playerhider.application.port.ImportantPlayers;
import com.uxplima.playerhider.application.port.PlayerDirectory;
import com.uxplima.playerhider.application.port.PlayerVisibility;
import com.uxplima.playerhider.application.port.VisibilityStore;
import com.uxplima.playerhider.domain.HidePolicy;
import com.uxplima.playerhider.domain.VisibilityState;

public final class ViewerVisibility {

    private final VisibilityStore store;
    private final PlayerDirectory directory;
    private final PlayerVisibility visibility;
    private final ImportantPlayers important;

    public ViewerVisibility(
            VisibilityStore store, PlayerDirectory directory, PlayerVisibility visibility, ImportantPlayers important) {
        this.store = Objects.requireNonNull(store, "store");
        this.directory = Objects.requireNonNull(directory, "directory");
        this.visibility = Objects.requireNonNull(visibility, "visibility");
        this.important = Objects.requireNonNull(important, "important");
    }

    public VisibilityState effectiveStateOf(UUID viewer, HidePolicy policy) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(policy, "policy");

        VisibilityState stored = store.find(viewer).orElse(VisibilityState.ALL);
        return directory
                .worldOf(viewer)
                .map(world -> policy.effectiveIn(stored, world))
                .orElse(VisibilityState.ALL);
    }

    public void apply(UUID viewer, HidePolicy policy) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(policy, "policy");

        VisibilityState state = effectiveStateOf(viewer, policy);
        for (UUID target : directory.online()) {
            if (!viewer.equals(target)) {
                applyDecided(viewer, target, state);
            }
        }
    }

    public void applyPair(UUID viewer, UUID target, HidePolicy policy) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(policy, "policy");

        if (viewer.equals(target)) {
            return;
        }
        applyDecided(viewer, target, effectiveStateOf(viewer, policy));
    }

    public void refreshAround(UUID player, HidePolicy policy) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(policy, "policy");

        apply(player, policy);
        for (UUID viewer : directory.online()) {
            if (!viewer.equals(player)) {
                applyPair(viewer, player, policy);
            }
        }
    }

    public int hiddenCount(UUID viewer, HidePolicy policy) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(policy, "policy");

        VisibilityState state = effectiveStateOf(viewer, policy);
        int hidden = 0;
        for (UUID target : directory.online()) {
            if (!viewer.equals(target) && !state.shows(important.isImportantTo(viewer, target))) {
                hidden++;
            }
        }
        return hidden;
    }

    private void applyDecided(UUID viewer, UUID target, VisibilityState state) {
        if (state.shows(important.isImportantTo(viewer, target))) {
            visibility.show(viewer, target);
        } else {
            visibility.hide(viewer, target);
        }
    }
}
