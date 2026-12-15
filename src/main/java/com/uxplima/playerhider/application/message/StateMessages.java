package com.uxplima.playerhider.application.message;

import java.util.Objects;

import com.uxplima.playerhider.domain.VisibilityState;

public record StateMessages(
        Keys name, Keys title, Keys subtitle, Keys actionBar, Keys chat, Keys toolName, Keys toolLore) {

    public StateMessages {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(subtitle, "subtitle");
        Objects.requireNonNull(actionBar, "actionBar");
        Objects.requireNonNull(chat, "chat");
        Objects.requireNonNull(toolName, "toolName");
        Objects.requireNonNull(toolLore, "toolLore");
    }

    public static StateMessages of(VisibilityState state) {
        Objects.requireNonNull(state, "state");
        return switch (state) {
            case ALL ->
                new StateMessages(
                        Keys.ALL_NAME,
                        Keys.ALL_TITLE,
                        Keys.ALL_SUBTITLE,
                        Keys.ALL_ACTION_BAR,
                        Keys.ALL_CHAT,
                        Keys.ALL_TOOL_NAME,
                        Keys.ALL_TOOL_LORE);
            case IMPORTANT ->
                new StateMessages(
                        Keys.IMPORTANT_NAME,
                        Keys.IMPORTANT_TITLE,
                        Keys.IMPORTANT_SUBTITLE,
                        Keys.IMPORTANT_ACTION_BAR,
                        Keys.IMPORTANT_CHAT,
                        Keys.IMPORTANT_TOOL_NAME,
                        Keys.IMPORTANT_TOOL_LORE);
            case NONE ->
                new StateMessages(
                        Keys.NONE_NAME,
                        Keys.NONE_TITLE,
                        Keys.NONE_SUBTITLE,
                        Keys.NONE_ACTION_BAR,
                        Keys.NONE_CHAT,
                        Keys.NONE_TOOL_NAME,
                        Keys.NONE_TOOL_LORE);
        };
    }
}
