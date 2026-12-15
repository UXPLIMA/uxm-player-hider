package com.uxplima.playerhider.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.playerhider.domain.VisibilityState;

public interface VisibilityStore {

    Optional<VisibilityState> find(UUID viewer);

    void save(UUID viewer, VisibilityState state);

    void delete(UUID viewer);
}
