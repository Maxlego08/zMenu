package fr.maxlego08.menu.api.dialog.canvas.source;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * One entry of a {@link CanvasSource}. In the list's template, {@code %entry%} is its id and {@code %entry_<field>%}
 * each field; an entry with an item adds {@code %entry_material%}, {@code %entry_amount%} and
 * {@code %entry_item_name%}, and an {@code item} element with {@code item: entry} draws it with its real tooltip. Every
 * value is shown as written, never read as colours, MiniMessage tags or placeholders.
 *
 * @param id     the id, stable across openings: actions and handlers find the entry with it
 * @param fields the text fields, by name
 * @param item   the item to draw, or null
 * @param icon   the glyph its icon is drawn with (a custom item), or null for the vanilla texture of the item's material
 * @since 1.2.0.0
 */
public record CanvasEntry(@NotNull String id, @NotNull Map<String, String> fields, @Nullable ItemStack item, @Nullable String icon) {

    /**
     * Copies the fields and the item, so the entry cannot change.
     *
     * @param id     the id
     * @param fields the text fields, by name
     * @param item   the item to draw, or null
     * @param icon   the glyph of its icon, or null
     */
    public CanvasEntry {
        Objects.requireNonNull(id, "id");
        fields = Map.copyOf(Objects.requireNonNull(fields, "fields"));
        item = item == null ? null : item.clone();
    }

    /**
     * Creates an entry with only an id.
     *
     * @param id the id
     * @return an entry without field nor item
     */
    public static @NotNull CanvasEntry of(@NotNull String id) {
        return new CanvasEntry(id, Map.of(), null, null);
    }

    /**
     * Creates an entry with text fields.
     *
     * @param id     the id
     * @param fields the fields
     * @return an entry without item
     */
    public static @NotNull CanvasEntry of(@NotNull String id, @NotNull Map<String, String> fields) {
        return new CanvasEntry(id, fields, null, null);
    }

    /**
     * Starts an entry.
     *
     * @param id the id
     * @return a builder
     */
    public static @NotNull Builder builder(@NotNull String id) {
        return new Builder(id);
    }

    /**
     * Reads a field.
     *
     * @param name a field name
     * @return its value, or null
     */
    public @Nullable String field(@NotNull String name) {
        return this.fields.get(name);
    }

    /**
     * Returns a copy of the item to draw.
     *
     * @return a copy of the item, or null
     */
    @Override
    public @Nullable ItemStack item() {
        return this.item == null ? null : this.item.clone();
    }

    /**
     * Builds a {@link CanvasEntry}.
     */
    public static final class Builder {

        private final String id;
        private final Map<String, String> fields = new LinkedHashMap<>();
        private ItemStack item;
        private String icon;

        private Builder(@NotNull String id) {
            this.id = Objects.requireNonNull(id, "id");
        }

        /**
         * Sets a text field.
         *
         * @param name  the field name
         * @param value its value
         * @return this builder
         */
        public @NotNull Builder field(@NotNull String name, @NotNull String value) {
            this.fields.put(Objects.requireNonNull(name, "name"), Objects.requireNonNull(value, "value"));
            return this;
        }

        /**
         * Sets a field from any value, written with {@link String#valueOf(Object)}.
         *
         * @param name  the field name
         * @param value its value
         * @return this builder
         */
        public @NotNull Builder field(@NotNull String name, @NotNull Object value) {
            return this.field(name, String.valueOf(value));
        }

        /**
         * Sets the item to draw.
         *
         * @param item the item, or null for none
         * @return this builder
         */
        public @NotNull Builder item(@Nullable ItemStack item) {
            this.item = item;
            return this;
        }

        /**
         * Sets the glyph the icon is drawn with.
         *
         * @param icon a glyph reference, such as {@code nexo:ruby}; it must be in {@link CanvasSource#icons()}
         * @return this builder
         */
        public @NotNull Builder icon(@Nullable String icon) {
            this.icon = icon;
            return this;
        }

        /**
         * Builds the entry.
         *
         * @return the entry
         */
        public @NotNull CanvasEntry build() {
            return new CanvasEntry(this.id, this.fields, this.item, this.icon);
        }
    }
}
