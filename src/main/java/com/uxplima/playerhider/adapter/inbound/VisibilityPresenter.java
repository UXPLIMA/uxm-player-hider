package com.uxplima.playerhider.adapter.inbound;

import java.time.Duration;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.playerhider.adapter.inbound.tool.HotbarTool;
import com.uxplima.playerhider.adapter.outbound.PluginSettings;
import com.uxplima.playerhider.adapter.outbound.StateFeedback;
import com.uxplima.playerhider.application.ChangeVisibility;
import com.uxplima.playerhider.application.ViewerVisibility;
import com.uxplima.playerhider.application.message.Keys;
import com.uxplima.playerhider.application.message.StateMessages;
import com.uxplima.playerhider.domain.HidePolicy;
import com.uxplima.playerhider.domain.VisibilityState;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class VisibilityPresenter {

    private final ChangeVisibility change;
    private final ViewerVisibility viewers;
    private final PluginSettings settings;
    private final Messages messages;
    private final StateFeedback feedback;
    private final HotbarTool tool;

    public VisibilityPresenter(
            ChangeVisibility change,
            ViewerVisibility viewers,
            PluginSettings settings,
            Messages messages,
            StateFeedback feedback,
            HotbarTool tool) {
        this.change = Objects.requireNonNull(change, "change");
        this.viewers = Objects.requireNonNull(viewers, "viewers");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
        this.tool = Objects.requireNonNull(tool, "tool");
    }

    public HidePolicy policyFor(Player player) {
        Objects.requireNonNull(player, "player");
        return settings.current().policy(player.hasPermission(PluginSettings.bypassPermission()));
    }

    public void cycle(Player player) {
        Objects.requireNonNull(player, "player");
        report(player, change.cycle(player.getUniqueId(), policyFor(player)));
    }

    public void set(Player player, VisibilityState state) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(state, "state");
        report(player, change.set(player.getUniqueId(), policyFor(player), state));
    }

    public void status(Player player) {
        Objects.requireNonNull(player, "player");

        HidePolicy policy = policyFor(player);
        VisibilityState state = viewers.effectiveStateOf(player.getUniqueId(), policy);
        messages.send(
                player,
                Keys.STATUS,
                Text.component(
                        "state", messages.render(player, StateMessages.of(state).name())),
                Text.placeholder("hidden", String.valueOf(viewers.hiddenCount(player.getUniqueId(), policy))));
    }

    private void report(Player player, ChangeVisibility.Outcome outcome) {
        switch (outcome) {
            case ChangeVisibility.Outcome.Changed changed -> {
                feedback.announce(player, changed.fact().state());
                tool.give(player, changed.fact().state());
            }
            case ChangeVisibility.Outcome.OnCooldown waiting ->
                messages.send(
                        player,
                        Keys.COOLDOWN,
                        Text.placeholder("seconds", String.valueOf(wholeSeconds(waiting.remaining()))));
            case ChangeVisibility.Outcome.WorldNotAllowed ignored -> messages.send(player, Keys.WORLD_NOT_ALLOWED);
            case ChangeVisibility.Outcome.Offline ignored -> {}
        }
    }

    private static long wholeSeconds(Duration remaining) {
        return (remaining.toMillis() + 999L) / 1000L;
    }
}
