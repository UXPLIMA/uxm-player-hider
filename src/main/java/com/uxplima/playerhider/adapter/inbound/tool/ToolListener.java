package com.uxplima.playerhider.adapter.inbound.tool;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import com.uxplima.playerhider.adapter.inbound.VisibilityPresenter;
import com.uxplima.playerhider.adapter.outbound.PluginSettings;

public final class ToolListener implements Listener {

    private final HotbarTool tool;
    private final VisibilityPresenter presenter;
    private final PluginSettings settings;

    public ToolListener(HotbarTool tool, VisibilityPresenter presenter, PluginSettings settings) {
        this.tool = Objects.requireNonNull(tool, "tool");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!tool.isTool(event.getItem())) {
            return;
        }
        event.setCancelled(true);
        presenter.cycle(event.getPlayer());
    }

    public boolean keeps(@org.jspecify.annotations.Nullable ItemStack item) {
        return locked() && tool.isTool(item);
    }

    private boolean locked() {
        PluginSettings.Tool current = settings.current().tool();
        return current.enabled() && current.lockInSlot();
    }
}
