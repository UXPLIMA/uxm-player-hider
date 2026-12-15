package com.uxplima.playerhider.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.playerhider.adapter.inbound.VisibilityPresenter;
import com.uxplima.playerhider.adapter.inbound.command.AdminCommand;
import com.uxplima.playerhider.adapter.inbound.command.HideCommand;
import com.uxplima.playerhider.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.playerhider.adapter.inbound.listener.LanguageListener;
import com.uxplima.playerhider.adapter.inbound.listener.SessionListener;
import com.uxplima.playerhider.adapter.inbound.tool.HotbarTool;
import com.uxplima.playerhider.adapter.inbound.tool.HotbarToolView;
import com.uxplima.playerhider.adapter.inbound.tool.ToolListener;
import com.uxplima.playerhider.adapter.outbound.BukkitPlayerDirectory;
import com.uxplima.playerhider.adapter.outbound.BukkitPlayerVisibility;
import com.uxplima.playerhider.adapter.outbound.PermissionImportantPlayers;
import com.uxplima.playerhider.adapter.outbound.PlayerHiderPlaceholders;
import com.uxplima.playerhider.adapter.outbound.PluginHealth;
import com.uxplima.playerhider.adapter.outbound.PluginSettings;
import com.uxplima.playerhider.adapter.outbound.SqlVisibilityStore;
import com.uxplima.playerhider.adapter.outbound.StateFeedback;
import com.uxplima.playerhider.application.ChangeVisibility;
import com.uxplima.playerhider.application.ViewerVisibility;
import com.uxplima.playerhider.application.message.Keys;
import com.uxplima.playerhider.application.port.ImportantPlayers;
import com.uxplima.playerhider.application.port.PlayerDirectory;
import com.uxplima.playerhider.application.port.PlayerVisibility;
import com.uxplima.playerhider.application.port.VisibilityStore;
import com.uxplima.playerhider.domain.HidePolicy;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandLine;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.PlayerCooldowns;
import com.uxplima.uxmlib.common.WarnOnce;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderExpansions;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import com.uxplima.uxmlib.item.HeldItemGuard;
import com.uxplima.uxmlib.packet.item.ItemViews;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.migration.MigrationResources;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageCopy;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import com.uxplima.uxmlib.storage.sync.DataSynchronizers;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.LocaleSource;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String THEME_FOLDER = "uxmTheme";

    private boolean placeholdersPublished;

    private static final String MESSAGES = "messages";

    private static final String MIGRATIONS = "db/migration";
    private static final String TOOL_MARKER = "tool";

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable Styler styler;

    private @Nullable Runnable unpublish;

    private @Nullable Messages messages;

    private @Nullable FilePlayerLanguages store;

    private @Nullable LanguageResolver resolver;

    private @Nullable Languages languages;

    private com.uxplima.uxmlib.scheduler.@Nullable TaskHandle saveTask;

    private static final java.time.Duration SAVE_PERIOD = java.time.Duration.ofMinutes(5L);

    private static final java.time.Duration LANGUAGE_WATCH = java.time.Duration.ofSeconds(1L);

    private @Nullable ItemViews itemViews;

    private @org.jspecify.annotations.Nullable Database database;
    private com.uxplima.uxmlib.storage.sql.@org.jspecify.annotations.Nullable StorageSettings storageOpened;

    private @org.jspecify.annotations.Nullable DataSynchronizer sync;

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"));
    }

    void wire() {
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        Path dataFolder = plugin.getDataFolder().toPath();
        Scheduler scheduler = new PaperScheduler(plugin);
        this.languages = readLanguages();
        reportLanguageProblems();

        FilePlayerLanguages chosen =
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.store = chosen;

        LanguageResolver languageResolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);
        this.resolver = languageResolver;
        LanguageChoices languageChoices = new LanguageChoices(
                this::foundLocales, languageResolver, settings.current().language());

        Messages messages = buildMessages(languageResolver);
        this.messages = messages;
        settings.afterReload(this::reloadMessages);
        WarnOnce warnings = new WarnOnce(message -> plugin.getSLF4JLogger().warn(message));

        Database openDatabase = openDatabase();
        this.database = openDatabase;
        DataSynchronizer sync = DataSynchronizers.forStore(
                settings.current().storage(),
                openDatabase,
                scheduler,
                settings.current().syncEvery());
        this.sync = sync;

        SqlVisibilityStore sqlStore = new SqlVisibilityStore(
                openDatabase, settings.current().storage().table("state"), scheduler, plugin.getSLF4JLogger(), sync);
        VisibilityStore store = sqlStore;
        PlayerDirectory directory = new BukkitPlayerDirectory(plugin.getServer());
        PlayerVisibility visibility = new BukkitPlayerVisibility(plugin, plugin.getServer(), scheduler);
        ImportantPlayers important =
                new PermissionImportantPlayers(plugin.getServer(), PluginSettings.importantPermission());

        ViewerVisibility viewers = new ViewerVisibility(store, directory, visibility, important);
        ChangeVisibility change = new ChangeVisibility(store, directory, viewers, PlayerCooldowns.create());

        HotbarTool tool = new HotbarTool(
                new NamespacedKey(plugin, TOOL_MARKER), settings, messages, styler(), scheduler, warnings);
        StateFeedback feedback = new StateFeedback(plugin.getServer(), messages, settings, scheduler, styler());
        VisibilityPresenter presenter = new VisibilityPresenter(change, viewers, settings, messages, feedback, tool);

        plugin.getServer().getPluginManager().registerEvents(sqlStore, plugin);
        SessionListener session = new SessionListener(viewers, change, presenter, tool, settings, scheduler);
        plugin.getServer().getPluginManager().registerEvents(session, plugin);
        sqlStore.whenChangedElsewhere(changed -> {
            org.bukkit.entity.Player player = plugin.getServer().getPlayer(changed);
            if (player != null) {
                session.showAgain(player);
            }
        });
        ToolListener toolListener = new ToolListener(tool, presenter, settings);
        plugin.getServer().getPluginManager().registerEvents(toolListener, plugin);
        plugin.getServer().getPluginManager().registerEvents(new HeldItemGuard(toolListener::keeps), plugin);

        registerCommands(dataFolder, scheduler, messages, presenter, languageChoices);
        plugin.getServer().getPluginManager().registerEvents(new LanguageListener(languageResolver), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());
        ItemViews views = new ItemViews(plugin, scheduler, new HotbarToolView(tool, this::languageOf, viewer -> {
            Player online = plugin.getServer().getPlayer(viewer);
            return online == null ? null : online.getName();
        }));
        views.followLanguage(holder -> messages.localeOf(holder).toLanguageTag(), LANGUAGE_WATCH);
        views.install();
        this.itemViews = views;
        registerPlaceholders(viewers);
        repairOnlinePlayers(scheduler, sqlStore, viewers, tool);
    }

    private void repairOnlinePlayers(
            Scheduler scheduler, SqlVisibilityStore store, ViewerVisibility viewers, HotbarTool tool) {
        List<Player> online = List.copyOf(plugin.getServer().getOnlinePlayers());
        if (online.isEmpty()) {
            return;
        }
        scheduler.async(() -> {
            for (Player player : online) {
                store.warm(player.getUniqueId());
            }
            for (Player player : online) {
                scheduler.entity(player, () -> {
                    HidePolicy policy =
                            settings.current().policy(player.hasPermission(PluginSettings.bypassPermission()));
                    viewers.refreshAround(player.getUniqueId(), policy);
                    if (settings.current().tool().enabled()
                            && policy.worlds().allows(player.getWorld().getName())) {
                        tool.give(player, viewers.effectiveStateOf(player.getUniqueId(), policy));
                    }
                });
            }
        });
    }

    private Optional<Locale> languageOf(UUID viewer) {
        ItemViews views = itemViews;
        return views == null ? Optional.empty() : views.languageOf(viewer).map(Locale::forLanguageTag);
    }

    private void registerPlaceholders(ViewerVisibility viewers) {
        this.unpublish = PlaceholderExpansions.registered(
                        PlayerHiderPlaceholders.IDENTIFIER,
                        new PlaceholderRegistry().fallback(new PlayerHiderPlaceholders(viewers, settings)),
                        "UXPLIMA",
                        plugin.getPluginMeta().getVersion())
                .orElse(null);
        this.placeholdersPublished = unpublish != null;
    }

    private java.util.List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        Database opened = this.database;
        com.uxplima.uxmlib.storage.sql.StorageSettings openedWith = this.storageOpened;
        return java.util.List.of(
                PluginHealth.storage(
                        () -> opened != null && opened.ping(),
                        () -> opened == null || openedWith == null ? "not open" : openedWith.describe(opened)),
                PluginHealth.placeholders(() -> placeholdersPublished));
    }

    private void takeThePlaceholdersDown() {
        if (unpublish != null) {
            unpublish.run();
            unpublish = null;
        }
    }

    void shutdown() {
        Operands.forgetEverything();
        takeThePlaceholdersDown();
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
        if (itemViews != null) {
            itemViews.uninstall();
            itemViews = null;
        }
        saveChoices();
        if (sync != null) {
            sync.close();
            sync = null;
        }
        if (database != null) {
            database.close();
            database = null;
        }
    }

    private void registerCommands(
            Path dataFolder,
            Scheduler scheduler,
            Messages messages,
            VisibilityPresenter presenter,
            LanguageChoices languageChoices) {
        ConfiguredCommands commands = ConfiguredCommands.load(dataFolder.resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(messages))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(languageChoices));

        if (commands.isEnabled(HideCommand.KEY, "hide")) {
            AnnotatedCommands.register(
                    plugin,
                    new HideCommand(
                            presenter,
                            messages,
                            languageChoices,
                            () -> settings.current().language()),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(AdminCommand.KEY, "uxmplayerhider")) {
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            settings, messages, plugin.getPluginMeta().getVersion(), scheduler, this::healthChecks),
                    resolvers,
                    scheduler);
        }
    }

    private Database openDatabase() {
        StorageSettings storage = settings.current().storage();
        Database opened = storage.open(plugin.getDataFolder().toPath(), plugin.getName());
        this.storageOpened = storage;
        Consumer<Database> migrate = into -> storage.migrate(
                into, MigrationResources.loadRequired(getClass().getClassLoader(), MIGRATIONS), "state");
        StorageCopy.atStart(storage, plugin.getDataFolder().toPath(), migrate, opened);
        return opened;
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private Messages buildMessages(LocaleSource locales) {
        return new Messages(loadCatalog(), locales);
    }

    private Locale defaultLocale() {
        return settings.current().language().defaultLocale();
    }

    private void reloadMessages() {
        if (messages == null) {
            return;
        }
        styler().reload(loadTheme());
        this.languages = readLanguages();
        reportLanguageProblems();
        LanguageResolver current = resolver;
        messages.reload(
                loadCatalog(),
                current == null ? LocaleSource.ofDefault(defaultLocale()) : current,
                Map.of(),
                TagResolver.empty());
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        Languages read = languages;
        if (read == null) {
            return;
        }
        for (String problem : read.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private MessageCatalog loadCatalog() {
        Languages read = languages;
        if (read == null) {
            read = readLanguages();
            this.languages = read;
        }
        return styler().style(read.catalog(), everyKey(), read.entries(), defaultLocale());
    }

    private java.util.Set<Locale> foundLocales() {
        Languages read = languages;
        return read == null ? java.util.Set.of(defaultLocale()) : read.locales();
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private static List<MessageKey> everyKey() {
        List<MessageKey> keys = new ArrayList<>(List.of(Keys.values()));
        keys.addAll(List.of(CommandLine.values()));
        return keys;
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
