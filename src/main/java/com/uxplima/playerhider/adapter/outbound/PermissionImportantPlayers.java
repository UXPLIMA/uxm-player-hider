package com.uxplima.playerhider.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.playerhider.application.port.ImportantPlayers;

public final class PermissionImportantPlayers implements ImportantPlayers {

    private final Server server;
    private final String permission;

    public PermissionImportantPlayers(Server server, String permission) {
        this.server = Objects.requireNonNull(server, "server");
        this.permission = Objects.requireNonNull(permission, "permission");
    }

    @Override
    public boolean isImportantTo(UUID viewer, UUID target) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");

        Player player = server.getPlayer(target);
        return player != null && player.hasPermission(permission);
    }
}
