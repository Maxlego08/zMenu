package fr.maxlego08.menu.api.dialog.canvas.widget;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.dialog.canvas.CanvasCondition;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.CanvasSections;
import fr.maxlego08.menu.api.dialog.canvas.CanvasStateService;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The keys every widget accepts:
 *
 * <pre>
 * key: music                    # the state key, %canvas_music%; the element name by default
 * default: "true"               # the value before the first change, may be a placeholder
 * keep: open                    # open (default) or session, see CanvasStateService.Keep
 * x: 10
 * y: 20
 * enabled: "%player_level% >= 5"  # optional condition: when false the widget takes no click
 * hover:                        # optional tooltip, %value% is the current value
 *   - "&lt;gray&gt;Now: %value%"
 * escape-placeholders: true
 * on-change:                    # zMenu actions run after each change, with %value% and %previous%
 *   - type: message
 *     messages: ["Music: %value%"]
 * texture-values: [ "", "_dark" ]  # optional, what a placeholder in its textures gives, see CanvasTextureValues
 * texture-default: ""
 * </pre>
 *
 * @param name               The element name.
 * @param key                The state key.
 * @param defaultValue       The value before the first change, as written.
 * @param keep               How long a change is kept.
 * @param x                  The x of the widget.
 * @param y                  The y of the widget.
 * @param enabled            The condition to take clicks, or null.
 * @param hover              The tooltip lines.
 * @param escapePlaceholders True to show the tags placeholders give as text.
 * @param onChange           The actions run after a change.
 * @param textures           The values of the placeholder in its textures.
 */
public record CanvasWidgetSettings(@NotNull String name, @NotNull String key, @NotNull String defaultValue, @NotNull CanvasStateService.Keep keep, int x, int y,
                                   @Nullable CanvasCondition enabled, @NotNull List<String> hover, boolean escapePlaceholders, @NotNull List<Action> onChange,
                                   @NotNull CanvasTextureValues textures) {

    /**
     * The keys {@link #read} reads.
     */
    public static final Set<String> KEYS = Set.of("type", "key", "default", "keep", "x", "y", "enabled", "hover", "escape-placeholders", "on-change",
            "texture-values", "texture-default");

    /**
     * Copies the lists, so the settings cannot change.
     *
     * @param name               The element name.
     * @param key                The state key.
     * @param defaultValue       The value before the first change, as written.
     * @param keep               How long a change is kept.
     * @param x                  The x of the widget.
     * @param y                  The y of the widget.
     * @param enabled            The condition to take clicks, or null.
     * @param hover              The tooltip lines.
     * @param escapePlaceholders True to show the tags placeholders give as text.
     * @param onChange           The actions run after a change.
     * @param textures           The values of the placeholder in its textures.
     */
    public CanvasWidgetSettings {
        hover = List.copyOf(hover);
        onChange = List.copyOf(onChange);
    }

    /**
     * Settings whose textures are used as written.
     *
     * @param name               The element name.
     * @param key                The state key.
     * @param defaultValue       The value before the first change, as written.
     * @param keep               How long a change is kept.
     * @param x                  The x of the widget.
     * @param y                  The y of the widget.
     * @param enabled            The condition to take clicks, or null.
     * @param hover              The tooltip lines.
     * @param escapePlaceholders True to show the tags placeholders give as text.
     * @param onChange           The actions run after a change.
     */
    public CanvasWidgetSettings(@NotNull String name, @NotNull String key, @NotNull String defaultValue, @NotNull CanvasStateService.Keep keep, int x, int y,
                                @Nullable CanvasCondition enabled, @NotNull List<String> hover, boolean escapePlaceholders, @NotNull List<Action> onChange) {
        this(name, key, defaultValue, keep, x, y, enabled, hover, escapePlaceholders, onChange, CanvasTextureValues.NONE);
    }

    /**
     * Adds the common keys to the keys of a widget type.
     *
     * @param keys The keys of a widget type.
     * @return Those keys and {@link #KEYS}, for {@link CanvasSections#rejectUnknownKeys}.
     */
    public static @NotNull Set<String> keys(@NotNull String... keys) {
        Set<String> all = new HashSet<>(KEYS);
        all.addAll(List.of(keys));
        return Set.copyOf(all);
    }

    /**
     * Reads the common settings of a widget.
     *
     * @param plugin       The plugin, to load the actions.
     * @param name         The element name.
     * @param section      The section of the widget.
     * @param source       Where it is read from, for error messages.
     * @param defaultValue The default value when the section has none.
     * @return The settings.
     */
    public static @NotNull CanvasWidgetSettings read(@NotNull MenuPlugin plugin, @NotNull String name, @NotNull ConfigurationSection section,
                                                     @NotNull String source, @NotNull String defaultValue) {
        String key = section.getString("key", name);
        if (!CanvasStateService.isValidKey(key)) {
            throw CanvasSections.error(name, source, "needs a key without spaces, dots or placeholders, and not dialog");
        }
        int x = section.contains("x") ? CanvasSections.requireInt(section, "x", name, source) : 0;
        int y = section.contains("y") ? CanvasSections.requireInt(section, "y", name, source) : 0;
        String keep = section.getString("keep", "open").toLowerCase(Locale.ROOT);
        if (!keep.equals("open") && !keep.equals("session")) throw CanvasSections.error(name, source, "needs keep: open or session");

        CanvasCondition enabled = null;
        if (section.contains("enabled")) {
            CanvasManager canvasManager = plugin.getCanvasManager();
            if (canvasManager == null) throw CanvasSections.error(name, source, "needs the canvas, which is off, to use enabled");
            enabled = canvasManager.condition(String.valueOf(section.get("enabled")));
        }

        List<Action> onChange = List.of();
        if (section.contains("on-change")) {
            if (!(section.getRoot() instanceof YamlConfiguration configuration) || section.getCurrentPath() == null) {
                throw CanvasSections.error(name, source, "must be read from a YAML file to use on-change");
            }
            onChange = plugin.getButtonManager().loadActions(configuration, section.getCurrentPath() + ".on-change", new File(source));
        }
        return new CanvasWidgetSettings(name, key, String.valueOf(section.get("default", defaultValue)), CanvasStateService.Keep.parse(keep), x, y,
                enabled,
                section.isList("hover") ? section.getStringList("hover") : section.contains("hover") ? List.of(section.getString("hover")) : List.of(),
                section.getBoolean("escape-placeholders", true), onChange, CanvasTextureValues.read(section, name, source));
    }

    /**
     * Writes the common settings into a section.
     *
     * @param section       The section to write to.
     * @param type          The widget type.
     * @param defaultValue  The default value of the widget type, left out when unchanged.
     */
    public void serialize(@NotNull ConfigurationSection section, @NotNull String type, @NotNull String defaultValue) {
        section.set("type", type);
        if (!this.key.equals(this.name)) section.set("key", this.key);
        if (!this.defaultValue.equals(defaultValue)) section.set("default", this.defaultValue);
        if (this.keep != CanvasStateService.Keep.OPEN) section.set("keep", "session");
        section.set("x", this.x);
        section.set("y", this.y);
        if (this.enabled != null) section.set("enabled", this.enabled.raw());
        if (!this.hover.isEmpty()) section.set("hover", this.hover);
        if (!this.escapePlaceholders) section.set("escape-placeholders", false);
        if (!this.onChange.isEmpty()) section.set("on-change", this.onChange.stream().map(Action::serialize).toList());
        this.textures.serialize(section);
    }
}
