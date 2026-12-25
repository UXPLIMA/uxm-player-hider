package com.uxplima.playerhider.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    LANGUAGE_CURRENT("language.current", "<tag:'HIDER'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'HIDER'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'HIDER'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'HIDER'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'HIDER'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER(
            "language.set-player", "<tag:'HIDER'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'HIDER'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'HIDER'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'HIDER'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'HIDER'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),

    USAGE("admin.usage", "<tag:'HIDER'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'HIDER'> <body>uxmPlayerHider <value><version>"),
    RELOADED("admin.reloaded", "<tag:'HIDER'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),

    STATUS("status", "<tag:'HIDER'> <body>You are showing <state><body>. Hidden right now: <value><hidden><body>."),

    ALL_NAME("state.all.name", "<good>everybody"),
    ALL_TITLE("state.all.title", "<good>Everybody"),
    ALL_SUBTITLE("state.all.subtitle", "<subtext>You can see the whole lobby."),
    ALL_ACTION_BAR("state.all.action-bar", "<good>Everybody is visible."),
    ALL_CHAT("state.all.chat", "<tag:'HIDER'> <body>You can see everybody again."),
    IMPORTANT_NAME("state.important.name", "<warn>only the people who matter"),
    IMPORTANT_TITLE("state.important.title", "<warn>Only the people who matter"),
    IMPORTANT_SUBTITLE("state.important.subtitle", "<subtext>Staff and friends stay visible."),
    IMPORTANT_ACTION_BAR("state.important.action-bar", "<warn>Only staff and friends are visible."),
    IMPORTANT_CHAT("state.important.chat", "<tag:'HIDER'> <body>The crowd is hidden. Staff and friends stay."),
    NONE_NAME("state.none.name", "<bad>nobody"),
    NONE_TITLE("state.none.title", "<bad>Nobody"),
    NONE_SUBTITLE("state.none.subtitle", "<subtext>The lobby is yours alone."),
    NONE_ACTION_BAR("state.none.action-bar", "<bad>Everybody is hidden."),
    NONE_CHAT("state.none.chat", "<tag:'HIDER'> <body>Everybody is hidden."),

    TOOL_TITLE("tool.title", "<h:'Player Visibility':5>"),
    TOOL_CRUMB("tool.crumb", "Lobby"),
    TOOL_LORE_DESCRIPTION("tool.lore.description", "Description"),
    TOOL_DESCRIPTION(
            "tool.description", "Choose who you see in the lobby.\nThe choice waits for you when you come back."),
    TOOL_LORE_DETAILS("tool.lore.details", "Details"),
    TOOL_STATUS_LABEL("tool.status-label", "Showing"),

    ALL_TOOL_NAME("tool.all.name", "<good>Everybody"),
    ALL_TOOL_LORE("tool.all.lore", "<cta>Right click<subtext> to hide the crowd"),
    IMPORTANT_TOOL_NAME("tool.important.name", "<warn>Staff and friends"),
    IMPORTANT_TOOL_LORE("tool.important.lore", "<cta>Right click<subtext> to hide everybody"),
    NONE_TOOL_NAME("tool.none.name", "<bad>Nobody"),
    NONE_TOOL_LORE("tool.none.lore", "<cta>Right click<subtext> to show everybody"),

    WORLD_NOT_ALLOWED("error.world-not-allowed", "<etag:'ERROR'> <body>You cannot hide players in this world."),
    COOLDOWN("error.cooldown", "<etag:'ERROR'> <body>Wait <value><seconds><body> more seconds."),

    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'HIDER'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_STORAGE("admin.doctor.check.storage", "storage"),
    DOCTOR_CHECK_PLACEHOLDERS("admin.doctor.check.placeholders", "placeholders"),
    DOCTOR_STORAGE_ANSWERED("admin.doctor.storage.answered", "the database answered: <where>"),
    DOCTOR_STORAGE_SILENT("admin.doctor.storage.silent", "the storage did not answer, so hiding choices are not saved"),
    DOCTOR_PLACEHOLDERS_PUBLISHED("admin.doctor.placeholders.published", "published"),
    DOCTOR_PLACEHOLDERS_ABSENT(
            "admin.doctor.placeholders.absent",
            "PlaceholderAPI is not on this server, so our placeholders show nothing; the rest works");
    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
