package fr.maxlego08.menu.requirement.actions;

import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The {@code data} of the {@code inventory} and {@code dialog} actions: values given to the menu they open, read there
 * as {@code %open_<key>%}. Each value may hold placeholders, resolved when the action runs.
 *
 * <pre>
 * - type: dialog
 *   dialog: homes
 *   data:
 *     target: "%player_name%"
 * </pre>
 */
public final class OpenDataTemplate {

    private static final OpenDataTemplate EMPTY = new OpenDataTemplate(Map.of());

    private final Map<String, TextTemplate> values;

    private OpenDataTemplate(@NotNull Map<String, TextTemplate> values) {
        this.values = values;
    }

    /**
     * @param value the {@code data} key as read: a map or a section, or null
     * @return the values, compiled once
     */
    public static @NotNull OpenDataTemplate of(@Nullable Object value) {
        Map<?, ?> map = value instanceof ConfigurationSection section ? section.getValues(false) : value instanceof Map<?, ?> raw ? raw : Map.of();
        if (map.isEmpty()) return EMPTY;
        Map<String, TextTemplate> values = new LinkedHashMap<>();
        map.forEach((key, entry) -> {
            if (key != null && entry != null) values.put(key.toString(), TextService.text(entry.toString()));
        });
        return new OpenDataTemplate(Collections.unmodifiableMap(values));
    }

    /**
     * @param values the values, already compiled
     * @return the values of an opening
     */
    public static @NotNull OpenDataTemplate ofTemplates(@NotNull Map<String, TextTemplate> values) {
        return values.isEmpty() ? EMPTY : new OpenDataTemplate(values);
    }

    /**
     * @return the values, by key, unmodifiable
     */
    public @NotNull Map<String, TextTemplate> values() {
        return this.values;
    }

    /**
     * @param placeholders the placeholders of the action
     * @param player       the player
     * @return the values for this opening
     */
    public @NotNull OpenData render(@NotNull Placeholders placeholders, @NotNull Player player) {
        if (this.values.isEmpty()) return OpenData.empty();
        OpenData.Builder builder = OpenData.builder();
        this.values.forEach((key, template) -> builder.value(key, TextService.render(template, placeholders, player)));
        return builder.build();
    }

    /**
     * Writes the values as written under {@code data}, when there are some.
     *
     * @param map the action's properties
     */
    public void serialize(@NotNull Map<String, Object> map) {
        if (this.values.isEmpty()) return;
        Map<String, String> sources = new LinkedHashMap<>();
        this.values.forEach((key, template) -> sources.put(key, TextService.source(template)));
        map.put("data", sources);
    }
}
