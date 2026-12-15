package com.uxplima.playerhider.application.port;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface PlayerDirectory {

    Collection<UUID> online();

    Optional<String> worldOf(UUID player);
}
