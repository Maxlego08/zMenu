package fr.maxlego08.menu.api.dialog.canvas.widget;

import fr.maxlego08.menu.api.dialog.canvas.CanvasRenderContext;
import fr.maxlego08.menu.api.dialog.canvas.CanvasSections;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The values a placeholder in a widget's textures can give, so one widget changes look with a state, like the
 * {@code texture-values} of a panel. Since the pack is generated before any player opens the dialog, each texture
 * is added to the pack once per value:
 *
 * <pre>
 * type: tabs
 * panel-selected: "journal%canvas_look%/tab_on"
 * panel-idle: "journal%canvas_look%/tab_off"
 * texture-values: [ "", "_midnight" ]   # what the placeholder can give
 * texture-default: ""                   # optional, the first value otherwise
 * </pre>
 * Every texture of the widget (panels, glyphs, track, knob, arrow…) may hold that placeholder, once. A result
 * outside the list draws the default. The textures of every value must have the same size.
 *
 * @param values       What the placeholder can give, without duplicates; empty when the widget has no
 *                     {@code texture-values}.
 * @param defaultValue The value drawn when the result is not in the list.
 */
public record CanvasTextureValues(@NotNull List<String> values, @NotNull String defaultValue) {

    /**
     * No values: the textures are used as written.
     */
    public static final CanvasTextureValues NONE = new CanvasTextureValues(List.of(), "");

    private static final Pattern PLACEHOLDER = Pattern.compile("%[^%\\s]+%");

    public CanvasTextureValues {
        values = List.copyOf(values);
    }

    /**
     * Reads {@code texture-values} and {@code texture-default} of a widget.
     *
     * @param section The widget section.
     * @param name    The element name, for error messages.
     * @param source  Where it is read from, for error messages.
     * @return The values, {@link #NONE} when the section has no {@code texture-values}.
     */
    public static @NotNull CanvasTextureValues read(@NotNull ConfigurationSection section, @NotNull String name, @NotNull String source) {
        if (!section.contains("texture-values")) {
            if (section.contains("texture-default")) throw CanvasSections.error(name, source, "has texture-default without texture-values");
            return NONE;
        }
        if (!section.isList("texture-values")) throw CanvasSections.error(name, source, "needs texture-values: a list of what its placeholder gives");
        Set<String> values = new LinkedHashSet<>();
        for (Object value : section.getList("texture-values", List.of())) values.add(value == null ? "" : String.valueOf(value));
        if (values.isEmpty()) throw CanvasSections.error(name, source, "needs at least one value in texture-values");
        String defaultValue = section.contains("texture-default") ? String.valueOf(section.get("texture-default")) : values.iterator().next();
        if (!values.contains(defaultValue)) {
            throw CanvasSections.error(name, source, "has texture-default " + defaultValue + ", which is not in texture-values");
        }
        return new CanvasTextureValues(new ArrayList<>(values), defaultValue);
    }

    /**
     * @return True when the widget has no {@code texture-values}.
     */
    public boolean isEmpty() {
        return this.values.isEmpty();
    }

    /**
     * Gives every texture the pack must hold for a reference.
     *
     * @param reference A texture or glyph reference, or null.
     * @return The reference once per value, or the reference alone when it holds no placeholder or there are no
     * values; empty for null.
     */
    public @NotNull List<String> expand(@Nullable String reference) {
        if (reference == null) return List.of();
        String placeholder = this.placeholder(reference);
        if (placeholder == null) return List.of(reference);
        Set<String> expanded = new LinkedHashSet<>();
        for (String value : this.values) expanded.add(reference.replace(placeholder, value));
        return List.copyOf(expanded);
    }

    /**
     * Gives the reference with the default value, as used to measure a texture before any player.
     *
     * @param reference A texture or glyph reference, or null.
     * @return The reference with the default value, or as written when it holds no placeholder.
     */
    public @Nullable String fallback(@Nullable String reference) {
        if (reference == null) return null;
        String placeholder = this.placeholder(reference);
        return placeholder == null ? reference : reference.replace(placeholder, this.defaultValue);
    }

    /**
     * Gives the reference to draw for a player.
     *
     * @param context   The player and the placeholders.
     * @param reference A texture or glyph reference, or null.
     * @return The reference with what the placeholder gives, or with the default when that is not in the list.
     */
    public @Nullable String resolve(@NotNull CanvasRenderContext context, @Nullable String reference) {
        if (reference == null) return null;
        String placeholder = this.placeholder(reference);
        if (placeholder == null) return reference;
        String value = context.resolve(placeholder).trim();
        return reference.replace(placeholder, this.values.contains(value) ? value : this.defaultValue);
    }

    /**
     * Writes {@code texture-values} and {@code texture-default}, when there are values.
     *
     * @param section The widget section.
     */
    public void serialize(@NotNull ConfigurationSection section) {
        if (this.isEmpty()) return;
        section.set("texture-values", this.values);
        if (!this.defaultValue.equals(this.values.getFirst())) section.set("texture-default", this.defaultValue);
    }

    private @Nullable String placeholder(@NotNull String reference) {
        if (this.isEmpty() || reference.indexOf('%') < 0) return null;
        Matcher matcher = PLACEHOLDER.matcher(reference);
        return matcher.find() ? matcher.group() : null;
    }
}
