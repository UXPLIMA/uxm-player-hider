package com.uxplima.playerhider.adapter.outbound;

import java.util.Locale;
import java.util.Objects;

import org.bukkit.OfflinePlayer;

import com.uxplima.playerhider.application.ViewerVisibility;
import com.uxplima.playerhider.domain.HidePolicy;
import com.uxplima.playerhider.domain.VisibilityState;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderProvider;
import org.jspecify.annotations.Nullable;

public final class PlayerHiderPlaceholders implements PlaceholderProvider {

    public static final String IDENTIFIER = "uxmplayerhider";

    private final ViewerVisibility viewers;
    private final PluginSettings settings;

    public PlayerHiderPlaceholders(ViewerVisibility viewers, PluginSettings settings) {
        this.viewers = Objects.requireNonNull(viewers, "viewers");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String parameter) {
        if (player == null) {
            return null;
        }
        HidePolicy policy = settings.current().policy(false);
        VisibilityState state = viewers.effectiveStateOf(player.getUniqueId(), policy);

        return switch (parameter.toLowerCase(Locale.ROOT)) {
            case "state" -> state.id();
            case "hiding" -> String.valueOf(state != VisibilityState.ALL);
            case "hidden" -> String.valueOf(viewers.hiddenCount(player.getUniqueId(), policy));
            default -> null;
        };
    }
}
