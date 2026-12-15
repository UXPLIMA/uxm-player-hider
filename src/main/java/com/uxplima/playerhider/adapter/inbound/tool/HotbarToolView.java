package com.uxplima.playerhider.adapter.inbound.tool;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmlib.packet.item.ItemView;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class HotbarToolView implements ItemView {

    private final HotbarTool tool;
    private final Function<UUID, Optional<Locale>> languageOf;
    private final Function<UUID, @Nullable String> nameOf;

    public HotbarToolView(
            HotbarTool tool, Function<UUID, Optional<Locale>> languageOf, Function<UUID, @Nullable String> nameOf) {
        this.tool = Objects.requireNonNull(tool, "tool");
        this.languageOf = Objects.requireNonNull(languageOf, "languageOf");
        this.nameOf = Objects.requireNonNull(nameOf, "nameOf");
    }

    @Override
    public ItemStack shownTo(UUID viewer, ItemStack real) {
        if (!tool.isTool(real)) {
            return real;
        }
        return languageOf
                .apply(viewer)
                .flatMap(language -> tool.worded(real, language, nameOf.apply(viewer)))
                .orElse(real);
    }
}
