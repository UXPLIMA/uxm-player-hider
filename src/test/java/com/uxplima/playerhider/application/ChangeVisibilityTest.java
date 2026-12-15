package com.uxplima.playerhider.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.playerhider.application.port.ImportantPlayers;
import com.uxplima.playerhider.application.port.PlayerDirectory;
import com.uxplima.playerhider.application.port.PlayerVisibility;
import com.uxplima.playerhider.application.port.VisibilityStore;
import com.uxplima.playerhider.domain.Cooldown;
import com.uxplima.playerhider.domain.HidePolicy;
import com.uxplima.playerhider.domain.VisibilityState;
import com.uxplima.playerhider.domain.WorldFilter;
import com.uxplima.playerhider.domain.event.VisibilityEvent;
import com.uxplima.uxmlib.common.PlayerCooldowns;
import org.junit.jupiter.api.Test;

class ChangeVisibilityTest {

    private static final UUID VIEWER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID FRIEND = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID STRANGER = UUID.fromString("00000000-0000-0000-0000-000000000003");

    private final HidePolicy hubOnly = new HidePolicy(new WorldFilter(Set.of("hub")), Cooldown.none());
    private final MemoryStore store = new MemoryStore();
    private final Directory directory = new Directory();
    private final Recorder visibility = new Recorder();
    private final ImportantPlayers important = (viewer, target) -> target.equals(FRIEND);
    private final ViewerVisibility viewers = new ViewerVisibility(store, directory, visibility, important);
    private long now;
    private final ChangeVisibility change =
            new ChangeVisibility(store, directory, viewers, PlayerCooldowns.withClock(() -> now));

    ChangeVisibilityTest() {
        directory.worlds.put(VIEWER, "hub");
        directory.worlds.put(FRIEND, "hub");
        directory.worlds.put(STRANGER, "hub");
    }

    @Test
    void cyclingToImportantHidesOnlyTheOthers() {
        ChangeVisibility.Outcome outcome = change.cycle(VIEWER, hubOnly);

        assertThat(outcome)
                .isEqualTo(new ChangeVisibility.Outcome.Changed(
                        new VisibilityEvent.VisibilityChanged(VIEWER, VisibilityState.ALL, VisibilityState.IMPORTANT)));
        assertThat(visibility.hidden).containsExactly(STRANGER);
        assertThat(visibility.shown).containsExactly(FRIEND);
        assertThat(viewers.hiddenCount(VIEWER, hubOnly)).isEqualTo(1);
    }

    @Test
    void noneHidesEveryoneButTheViewerThemselves() {
        change.set(VIEWER, hubOnly, VisibilityState.NONE);

        assertThat(visibility.hidden).containsExactlyInAnyOrder(FRIEND, STRANGER);
        assertThat(visibility.hidden).doesNotContain(VIEWER);
    }

    @Test
    void aWorldOutsideTheListRefusesTheChange() {
        directory.worlds.put(VIEWER, "survival");

        assertThat(change.cycle(VIEWER, hubOnly)).isEqualTo(new ChangeVisibility.Outcome.WorldNotAllowed("survival"));
        assertThat(store.find(VIEWER)).isEmpty();
    }

    @Test
    void aStoredChoiceDoesNotHideAnyoneOutsideTheList() {
        store.save(VIEWER, VisibilityState.NONE);
        directory.worlds.put(VIEWER, "survival");

        viewers.apply(VIEWER, hubOnly);

        assertThat(visibility.hidden).isEmpty();
        assertThat(viewers.effectiveStateOf(VIEWER, hubOnly)).isEqualTo(VisibilityState.ALL);
    }

    @Test
    void anOfflineViewerChangesNothing() {
        directory.worlds.remove(VIEWER);

        assertThat(change.cycle(VIEWER, hubOnly)).isEqualTo(new ChangeVisibility.Outcome.Offline());
    }

    @Test
    void aSecondToggleWaitsOutTheCooldown() {
        HidePolicy slow = new HidePolicy(WorldFilter.everywhere(), new Cooldown(Duration.ofSeconds(3)));
        change.cycle(VIEWER, slow);
        now += 1000;

        assertThat(change.cycle(VIEWER, slow))
                .isEqualTo(new ChangeVisibility.Outcome.OnCooldown(Duration.ofSeconds(2)));

        change.forget(VIEWER);
        assertThat(change.cycle(VIEWER, slow)).isInstanceOf(ChangeVisibility.Outcome.Changed.class);
        assertThat(store.find(VIEWER)).contains(VisibilityState.NONE);
    }

    @Test
    void aNewcomerIsHiddenFromViewersWhoHideEveryone() {
        store.save(FRIEND, VisibilityState.NONE);
        UUID newcomer = UUID.fromString("00000000-0000-0000-0000-000000000004");
        directory.worlds.put(newcomer, "hub");

        viewers.refreshAround(newcomer, hubOnly);

        assertThat(visibility.pairsHidden).contains(List.of(FRIEND, newcomer));
        assertThat(visibility.pairsHidden).doesNotContain(List.of(VIEWER, newcomer));
    }

    private static final class MemoryStore implements VisibilityStore {
        private final Map<UUID, VisibilityState> states = new HashMap<>();

        @Override
        public Optional<VisibilityState> find(UUID viewer) {
            return Optional.ofNullable(states.get(viewer));
        }

        @Override
        public void save(UUID viewer, VisibilityState state) {
            states.put(viewer, state);
        }

        @Override
        public void delete(UUID viewer) {
            states.remove(viewer);
        }
    }

    private static final class Directory implements PlayerDirectory {
        private final Map<UUID, String> worlds = new LinkedHashMap<>();

        @Override
        public Collection<UUID> online() {
            return List.copyOf(worlds.keySet());
        }

        @Override
        public Optional<String> worldOf(UUID player) {
            return Optional.ofNullable(worlds.get(player));
        }
    }

    private static final class Recorder implements PlayerVisibility {
        private final Set<UUID> hidden = new HashSet<>();
        private final Set<UUID> shown = new HashSet<>();
        private final Set<List<UUID>> pairsHidden = new HashSet<>();

        @Override
        public void hide(UUID viewer, UUID target) {
            if (viewer.equals(VIEWER)) {
                hidden.add(target);
            }
            pairsHidden.add(List.of(viewer, target));
        }

        @Override
        public void show(UUID viewer, UUID target) {
            if (viewer.equals(VIEWER)) {
                shown.add(target);
            }
        }
    }
}
