package com.uxplima.playerhider.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.uxplima.playerhider.domain.Cooldown;
import com.uxplima.playerhider.domain.HidePolicy;
import com.uxplima.playerhider.domain.VisibilityState;
import com.uxplima.playerhider.domain.WorldFilter;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sync.DataSynchronizers;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;

public final class PluginSettings {

    private static final String IMPORTANT_PERMISSION = "uxmplayerhider.important";
    private static final String BYPASS_PERMISSION = "uxmplayerhider.cooldown.bypass";

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        return HoconConfig.load(file).mergeDefaults("config.conf", resources);
    }

    public record Icon(String material, boolean glow, int customModelData) {

        public Icon {
            Objects.requireNonNull(material, "material");
            if (material.isBlank()) {
                throw new IllegalArgumentException("a tool icon needs a material");
            }
            if (customModelData < 0) {
                throw new IllegalArgumentException("a custom model data must not be negative, got: " + customModelData);
            }
        }
    }

    public record Tool(
            boolean enabled,
            int slot,
            boolean lockInSlot,
            boolean giveOnJoin,
            boolean giveOnRespawn,
            boolean giveOnWorldChange,
            boolean selectOnGive,
            Map<VisibilityState, Icon> icons) {

        public Tool {
            Objects.requireNonNull(icons, "icons");
            if (slot < 0 || slot > 8) {
                throw new IllegalArgumentException("tool.slot must be a hotbar slot, 0 to 8, got: " + slot);
            }
            icons = Map.copyOf(icons);
            for (VisibilityState state : VisibilityState.values()) {
                if (!icons.containsKey(state)) {
                    throw new IllegalArgumentException("tool.icons has no entry for the state " + state.id());
                }
            }
        }

        public Icon iconFor(VisibilityState state) {
            Objects.requireNonNull(state, "state");
            Icon found = icons.get(state);
            if (found == null) {
                throw new IllegalStateException("no tool icon for the state " + state.id());
            }
            return found;
        }
    }

    public record Snapshot(
            LanguageSettings language,
            StorageSettings storage,
            Duration syncEvery,
            WorldFilter worlds,
            Cooldown cooldown,
            Tool tool,
            Map<VisibilityState, List<String>> effects) {

        public Snapshot {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(storage, "storage");
            Objects.requireNonNull(syncEvery, "syncEvery");
            Objects.requireNonNull(worlds, "worlds");
            Objects.requireNonNull(cooldown, "cooldown");
            Objects.requireNonNull(tool, "tool");
            Objects.requireNonNull(effects, "effects");
            effects = Map.copyOf(effects);
        }

        public HidePolicy policy(boolean bypassCooldown) {
            return new HidePolicy(worlds, bypassCooldown ? Cooldown.none() : cooldown);
        }

        public List<String> effectsFor(VisibilityState state) {
            Objects.requireNonNull(state, "state");
            List<String> found = effects.get(state);
            if (found == null) {
                throw new IllegalStateException("no effects for the state " + state.id());
            }
            return found;
        }
    }

    private final Path file;

    private volatile Snapshot current;

    public PluginSettings(Path file) {
        this.file = Objects.requireNonNull(file, "file");
        this.current = read();
    }

    public Snapshot current() {
        return current;
    }

    public static String importantPermission() {
        return IMPORTANT_PERMISSION;
    }

    public static String bypassPermission() {
        return BYPASS_PERMISSION;
    }

    private final List<Runnable> afterReload = new ArrayList<>();

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        this.current = read();
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read() {
        HoconConfig config = HoconConfig.load(file);
        return new Snapshot(
                language(config),
                readStorage(config),
                DataSynchronizers.every(config, "storage"),
                new WorldFilter(Set.copyOf(config.getList("worlds", String.class))),
                new Cooldown(Duration.ofMillis(config.getLong("cooldown.ms", 2000L))),
                readTool(config),
                readEffects(config));
    }

    private static StorageSettings readStorage(HoconConfig config) {
        return StorageSettings.read(config, "storage", "playerhider.db", "uxmplayerhider_");
    }

    private Tool readTool(HoconConfig config) {
        Map<VisibilityState, Icon> icons = new EnumMap<>(VisibilityState.class);
        for (VisibilityState state : VisibilityState.values()) {
            String base = "tool.icons." + state.id() + ".";
            icons.put(
                    state,
                    new Icon(
                            config.getString(base + "material", defaultMaterial(state)),
                            config.getBoolean(base + "glow", false),
                            config.getInt(base + "custom-model-data", 0)));
        }
        return new Tool(
                config.getBoolean("tool.enabled", true),
                config.getInt("tool.slot", 8),
                config.getBoolean("tool.lock-in-slot", true),
                config.getBoolean("tool.give-on-join", true),
                config.getBoolean("tool.give-on-respawn", true),
                config.getBoolean("tool.give-on-world-change", true),
                config.getBoolean("tool.select-on-give", false),
                icons);
    }

    private Map<VisibilityState, List<String>> readEffects(HoconConfig config) {
        Map<VisibilityState, List<String>> effects = new EnumMap<>(VisibilityState.class);
        for (VisibilityState state : VisibilityState.values()) {
            effects.put(state, readActions(config, state));
        }
        return effects;
    }

    private List<String> readActions(HoconConfig config, VisibilityState state) {
        if (config.nodeAt("feedback", "effects", state.id()).virtual()) {
            return shipped(state);
        }
        return List.copyOf(config.getList("feedback.effects." + state.id(), String.class));
    }

    private static List<String> shipped(VisibilityState state) {
        String base = "@state." + state.id() + ".";
        return List.of(
                "[subtitle] " + base + "title | " + base + "subtitle 0.1 1.2 0.3",
                "[actionbar] " + base + "action-bar",
                "[sound] " + shippedSound(state));
    }

    private static String shippedSound(VisibilityState state) {
        return switch (state) {
            case ALL -> "block.note_block.pling 0.7 1.5";
            case IMPORTANT -> "block.note_block.pling 0.7 1.2";
            case NONE -> "block.note_block.bass 0.7 0.8";
        };
    }

    private static String defaultMaterial(VisibilityState state) {
        return switch (state) {
            case ALL -> "LIME_DYE";
            case IMPORTANT -> "YELLOW_DYE";
            case NONE -> "GRAY_DYE";
        };
    }

    private static LanguageSettings language(HoconConfig config) {
        return new LanguageSettings(
                localeOf(config.getString("language.default", "en"), Locale.ENGLISH),
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }
}
