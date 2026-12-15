package com.uxplima.playerhider.adapter.inbound.tool;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import net.kyori.adventure.text.Component;

import com.uxplima.playerhider.adapter.outbound.PluginSettings;
import com.uxplima.playerhider.application.message.Keys;
import com.uxplima.playerhider.application.message.StateMessages;
import com.uxplima.playerhider.domain.VisibilityState;
import com.uxplima.uxmlib.common.WarnOnce;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.gui.style.Tiles;
import com.uxplima.uxmlib.item.HeldItems;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.Items;
import com.uxplima.uxmlib.item.Pdc;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.jspecify.annotations.Nullable;

public final class HotbarTool {

    private static final Material FALLBACK_MATERIAL = Material.PAPER;

    private static final int HOTBAR_SIZE = 9;

    private final NamespacedKey marker;
    private final PluginSettings settings;
    private final Messages messages;
    private final Styler styler;
    private final Scheduler scheduler;
    private final WarnOnce warnings;

    public HotbarTool(
            NamespacedKey marker,
            PluginSettings settings,
            Messages messages,
            Styler styler,
            Scheduler scheduler,
            WarnOnce warnings) {
        this.marker = Objects.requireNonNull(marker, "marker");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.warnings = Objects.requireNonNull(warnings, "warnings");
    }

    public boolean isTool(@Nullable ItemStack item) {
        return item != null && !item.getType().isAir() && Pdc.read(item).has(marker, PersistentDataType.STRING);
    }

    public void give(Player player, VisibilityState state) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(state, "state");

        PluginSettings.Tool tool = settings.current().tool();
        if (!tool.enabled()) {
            return;
        }
        scheduler.entity(player, () -> {
            PlayerInventory inventory = player.getInventory();
            int slot = HeldItems.place(inventory, tool.slot(), build(player, state), this::isTool);
            if (tool.selectOnGive() && slot >= 0 && slot < HOTBAR_SIZE) {
                inventory.setHeldItemSlot(slot);
            }
        });
    }

    public Optional<ItemStack> worded(ItemStack real, Locale locale, @Nullable String viewerName) {
        Objects.requireNonNull(real, "real");
        Objects.requireNonNull(locale, "locale");
        Optional<VisibilityState> state =
                Pdc.read(real).get(marker, PersistentDataType.STRING).flatMap(VisibilityState::byId);
        return state.map(shown -> {
            Function<MessageKey, Component> words = key -> messages.render(locale, viewerName, key);
            ItemMeta drawn = ItemBuilder.of(real.getType())
                    .name(Tiles.blankName())
                    .lore(titledLore(words, StateMessages.of(shown)))
                    .build()
                    .getItemMeta();
            ItemStack worded = real.clone();
            worded.editMeta(meta -> {
                meta.displayName(drawn.displayName());
                meta.lore(drawn.lore());
            });
            return worded;
        });
    }

    public void remove(Player player) {
        Objects.requireNonNull(player, "player");
        scheduler.entity(player, () -> {
            HeldItems.takeBack(player.getInventory(), this::isTool);
        });
    }

    public ItemStack build(Player viewer, VisibilityState state) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(state, "state");

        PluginSettings.Icon icon = settings.current().tool().iconFor(state);
        StateMessages keys = StateMessages.of(state);

        ItemBuilder builder = ItemBuilder.of(materialOf(icon))
                .name(Tiles.blankName())
                .lore(titledLore(key -> messages.render(viewer, key), keys))
                .glow(icon.glow());
        if (icon.customModelData() > 0) {
            builder.customModelData(icon.customModelData());
        }

        ItemStack item = builder.vanillaTooltip(false).build();
        Items.editPdc(item, pdc -> Pdc.set(pdc, marker, PersistentDataType.STRING, state.id()));
        return item;
    }

    private Component lore(Function<MessageKey, Component> words, StateMessages keys) {
        return Lore.of(styler.theme())
                .crumb(words.apply(Keys.TOOL_CRUMB))
                .description(words.apply(Keys.TOOL_LORE_DESCRIPTION), words.apply(Keys.TOOL_DESCRIPTION))
                .details(words.apply(Keys.TOOL_LORE_DETAILS))
                .status(words.apply(Keys.TOOL_STATUS_LABEL), words.apply(keys.toolName()))
                .action(words.apply(keys.toolLore()))
                .build();
    }

    private Component titledLore(Function<MessageKey, Component> words, StateMessages keys) {
        return Tiles.titled(styler.theme(), words.apply(Keys.TOOL_TITLE), lore(words, keys));
    }

    private Material materialOf(PluginSettings.Icon icon) {
        Material material = Material.matchMaterial(icon.material());
        if (material == null || material.isAir()) {
            warnings.warn(
                    "material:" + icon.material(),
                    "There is no material named " + icon.material() + "; the tool falls back to " + FALLBACK_MATERIAL);
            return FALLBACK_MATERIAL;
        }
        return material;
    }
}
