package com.uxplima.playerhider.domain.event;

import java.util.UUID;

import com.uxplima.playerhider.domain.VisibilityState;

public sealed interface VisibilityEvent {

    record VisibilityChanged(UUID viewer, VisibilityState previous, VisibilityState state) implements VisibilityEvent {}
}
