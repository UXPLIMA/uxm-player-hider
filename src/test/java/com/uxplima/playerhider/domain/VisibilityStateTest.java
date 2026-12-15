package com.uxplima.playerhider.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Set;

import org.junit.jupiter.api.Test;

class VisibilityStateTest {

    @Test
    void theToggleCyclesAllImportantNone() {
        assertThat(VisibilityState.ALL.next()).isEqualTo(VisibilityState.IMPORTANT);
        assertThat(VisibilityState.IMPORTANT.next()).isEqualTo(VisibilityState.NONE);
        assertThat(VisibilityState.NONE.next()).isEqualTo(VisibilityState.ALL);
    }

    @Test
    void eachStateShowsWhatItSays() {
        assertThat(VisibilityState.ALL.shows(false)).isTrue();
        assertThat(VisibilityState.IMPORTANT.shows(true)).isTrue();
        assertThat(VisibilityState.IMPORTANT.shows(false)).isFalse();
        assertThat(VisibilityState.NONE.shows(true)).isFalse();
    }

    @Test
    void aStateIsReadFromItsIdWithoutCase() {
        assertThat(VisibilityState.byId(" Important ")).contains(VisibilityState.IMPORTANT);
        assertThat(VisibilityState.byId("hidden")).isEmpty();
    }

    @Test
    void anEmptyWorldListAllowsEveryWorld() {
        assertThat(WorldFilter.everywhere().allows("anything")).isTrue();

        WorldFilter hub = new WorldFilter(Set.of(" Hub ", ""));
        assertThat(hub.allows("hub")).isTrue();
        assertThat(hub.allows("survival")).isFalse();
    }

    @Test
    void outsideTheAllowedWorldsEveryoneIsShown() {
        HidePolicy policy = new HidePolicy(new WorldFilter(Set.of("hub")), Cooldown.none());

        assertThat(policy.effectiveIn(VisibilityState.NONE, "hub")).isEqualTo(VisibilityState.NONE);
        assertThat(policy.effectiveIn(VisibilityState.NONE, "survival")).isEqualTo(VisibilityState.ALL);
    }

    @Test
    void aCooldownCannotBeNegative() {
        assertThatThrownBy(() -> new Cooldown(Duration.ofSeconds(-1))).isInstanceOf(IllegalArgumentException.class);
    }
}
