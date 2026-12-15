package com.uxplima.playerhider.adapter.outbound;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.playerhider.application.port.PlayerDirectory;

public final class BukkitPlayerDirectory implements PlayerDirectory {

    private final Server server;

    public BukkitPlayerDirectory(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public Collection<UUID> online() {
        Collection<? extends Player> players = server.getOnlinePlayers();
        List<UUID> ids = new ArrayList<>(players.size());
        for (Player player : players) {
            ids.add(player.getUniqueId());
        }
        return List.copyOf(ids);
    }

    @Override
    public Optional<String> worldOf(UUID player) {
        Objects.requireNonNull(player, "player");
        Player found = server.getPlayer(player);
        return found == null ? Optional.empty() : Optional.of(found.getWorld().getName());
    }
}
