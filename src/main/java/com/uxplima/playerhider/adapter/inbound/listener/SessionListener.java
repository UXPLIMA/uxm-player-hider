package com.uxplima.playerhider.adapter.inbound.listener;

import java.time.Duration;
import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import com.uxplima.playerhider.adapter.inbound.VisibilityPresenter;
import com.uxplima.playerhider.adapter.inbound.tool.HotbarTool;
import com.uxplima.playerhider.adapter.outbound.PluginSettings;
import com.uxplima.playerhider.application.ChangeVisibility;
import com.uxplima.playerhider.application.ViewerVisibility;
import com.uxplima.playerhider.domain.HidePolicy;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class SessionListener implements Listener {

    private static final Duration ONE_TICK = Duration.ofMillis(50L);

    private final ViewerVisibility viewers;
    private final ChangeVisibility change;
    private final VisibilityPresenter presenter;
    private final HotbarTool tool;
    private final PluginSettings settings;
    private final Scheduler scheduler;

    public SessionListener(
            ViewerVisibility viewers,
            ChangeVisibility change,
            VisibilityPresenter presenter,
            HotbarTool tool,
            PluginSettings settings,
            Scheduler scheduler) {
        this.viewers = Objects.requireNonNull(viewers, "viewers");
        this.change = Objects.requireNonNull(change, "change");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
        this.tool = Objects.requireNonNull(tool, "tool");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        scheduler.entityLater(player, ONE_TICK, () -> {
            viewers.refreshAround(player.getUniqueId(), presenter.policyFor(player));
            updateTool(player, settings.current().tool().giveOnJoin());
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        scheduler.entityLater(player, ONE_TICK, () -> {
            viewers.refreshAround(player.getUniqueId(), presenter.policyFor(player));
            updateTool(player, settings.current().tool().giveOnRespawn());
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        viewers.refreshAround(player.getUniqueId(), presenter.policyFor(player));
        updateTool(player, settings.current().tool().giveOnWorldChange());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        change.forget(event.getPlayer().getUniqueId());
    }

    public void showAgain(Player player) {
        scheduler.entity(player, () -> {
            viewers.apply(player.getUniqueId(), presenter.policyFor(player));
            updateTool(player, settings.current().tool().giveOnJoin());
        });
    }

    private void updateTool(Player player, boolean giveHere) {
        PluginSettings.Snapshot snapshot = settings.current();
        if (!snapshot.tool().enabled()) {
            return;
        }
        HidePolicy policy = presenter.policyFor(player);
        if (!policy.worlds().allows(player.getWorld().getName())) {
            tool.remove(player);
            return;
        }
        if (giveHere) {
            tool.give(player, viewers.effectiveStateOf(player.getUniqueId(), policy));
        }
    }
}
