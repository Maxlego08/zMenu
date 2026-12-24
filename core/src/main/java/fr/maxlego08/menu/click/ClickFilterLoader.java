package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.item.click.ClickFilter;
import fr.maxlego08.menu.api.item.click.ClickHand;
import fr.maxlego08.menu.api.item.click.ClickTarget;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reads the {@code clicks}, {@code target} and {@code hand} keys of an item that does something when a player clicks with
 * it. A mistake is reported with the file, and read as the default.
 */
public final class ClickFilterLoader {

    private final ConfigurationSection section;
    private final File file;

    public ClickFilterLoader(@NotNull ConfigurationSection section, @NotNull File file) {
        this.section = section;
        this.file = file;
    }

    /**
     * Reads a list of clicks, or a single one.
     *
     * @param key      the key
     * @param all      what {@code ALL} and {@code ANY} mean
     * @param fallback the clicks when none is written
     * @return the clicks, never empty unless the fallback is
     */
    public @NotNull Set<ClickType> clicks(@NotNull String key, @NotNull Collection<ClickType> all, @NotNull Collection<ClickType> fallback) {
        Set<ClickType> clicks = EnumSet.noneOf(ClickType.class);
        for (String name : strings(this.section.get(key))) {
            if (name.equalsIgnoreCase("all") || name.equalsIgnoreCase("any")) {
                clicks.addAll(all);
                continue;
            }
            ClickType click = find(ClickType.class, name);
            if (click != null && ClickFilter.CLICKS.contains(click)) {
                clicks.add(click);
            } else {
                this.report("The click " + name + (click == null ? " does not exist" : " cannot be done with an item in the hand"), key, ClickFilter.CLICKS + " or ALL");
            }
        }
        if (clicks.isEmpty()) clicks.addAll(fallback);
        return clicks;
    }

    public @NotNull ClickTarget target(@NotNull String key) {
        return this.one(key, ClickTarget.class, ClickTarget.BOTH);
    }

    /**
     * YAML reads {@code off} without quotes as {@code false}, so that is the off hand too.
     */
    public @NotNull ClickHand hand(@NotNull ClickHand fallback) {
        if (Boolean.FALSE.equals(this.section.get("hand"))) return ClickHand.OFF;
        return this.one("hand", ClickHand.class, fallback);
    }

    private <E extends Enum<E>> E one(String key, Class<E> type, E fallback) {
        String name = this.section.getString(key);
        if (name == null) return fallback;
        E value = find(type, name);
        if (value != null) return value;
        List<String> names = Arrays.stream(type.getEnumConstants()).map(constant -> constant.name().toLowerCase(Locale.ROOT)).toList();
        this.report("The value " + name + " does not exist, using " + fallback.name().toLowerCase(Locale.ROOT), key, names.toString());
        return fallback;
    }

    private void report(String problem, String key, String expected) {
        Logger.info(problem + " at " + this.section.getCurrentPath() + "." + key + " in " + this.file.getAbsolutePath() + ". Expected: " + expected, Logger.LogType.WARNING);
    }

    static @NotNull List<String> strings(@Nullable Object value) {
        if (value instanceof List<?> list) return list.stream().map(String::valueOf).map(String::strip).toList();
        return value == null ? List.of() : List.of(value.toString().strip());
    }

    static <E extends Enum<E>> @Nullable E find(@NotNull Class<E> type, @NotNull String name) {
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equalsIgnoreCase(name.strip())) return constant;
        }
        return null;
    }
}
