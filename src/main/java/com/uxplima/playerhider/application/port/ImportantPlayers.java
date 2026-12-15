package com.uxplima.playerhider.application.port;

import java.util.UUID;

public interface ImportantPlayers {

    boolean isImportantTo(UUID viewer, UUID target);
}
