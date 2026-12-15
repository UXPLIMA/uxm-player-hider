package com.uxplima.playerhider.application.port;

import java.util.UUID;

public interface PlayerVisibility {

    void hide(UUID viewer, UUID target);

    void show(UUID viewer, UUID target);
}
