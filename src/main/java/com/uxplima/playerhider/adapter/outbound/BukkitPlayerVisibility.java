package com.uxplima.playerhider.adapter.outbound;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import com.uxplima.playerhider.application.port.PlayerVisibility;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class BukkitPlayerVisibility implements PlayerVisibility {

    private final Plugin plugin;
    private final Server server;
    private final Scheduler scheduler;

    public BukkitPlayerVisibility(Plugin plugin, Server server, Scheduler scheduler) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public void hide(UUID viewer, UUID target) {
        onViewerThread(viewer, target, (seer, seen) -> seer.hidePlayer(plugin, seen));
    }

    @Override
    public void show(UUID viewer, UUID target) {
        onViewerThread(viewer, target, (seer, seen) -> seer.showPlayer(plugin, seen));
    }

    private void onViewerThread(UUID viewer, UUID target, BiConsumer<Player, Player> action) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");

        Player seer = server.getPlayer(viewer);
        if (seer == null) {
            return;
        }
        scheduler.entity(seer, () -> {
            Player currentViewer = server.getPlayer(viewer);
            Player currentTarget = server.getPlayer(target);
            if (currentViewer != null && currentTarget != null) {
                action.accept(currentViewer, currentTarget);
            }
        });
    }
}
