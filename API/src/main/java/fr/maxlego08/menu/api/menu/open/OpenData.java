package fr.maxlego08.menu.api.menu.open;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Values given to one opening of a menu, such as the target player or the selected home. They are kept while the
 * menu is drawn again (a page, a refresh, a canvas click) and in the history, so "back" restores them.
 * <p>
 * Inside the menu a value is the placeholder {@code %open_<key>%}; anywhere else, for the menu the player sees,
 * {@code %zmenu_open_<key>%}. Values are shown as written: never read as colour codes, MiniMessage tags or
 * placeholders, since they often hold text a player wrote.
 *
 * <pre>{@code
 * menuService.open(MenuOpenRequest.builder(player, menu).data("target", target.getName()).build());
 * }</pre>
 *
 * @param values the values, by key
 * @param state  the initial values of the dialog canvas state, by key, written when a dialog is opened (not when
 *               it is drawn again); ignored by chest menus
 * @since 1.2.0.0
 */
public record OpenData(@NotNull Map<String, String> values, @NotNull Map<String, String> state) {

    /**
     * The prefix of the placeholders of the values, inside a menu.
     */
    public static final String PLACEHOLDER_PREFIX = "open_";

    private static final OpenData EMPTY = new OpenData(Map.of(), Map.of());

    public OpenData {
        values = Map.copyOf(Objects.requireNonNull(values, "values"));
        state = Map.copyOf(Objects.requireNonNull(state, "state"));
    }

    /**
     * @return no value and no state
     */
    @Contract(pure = true)
    public static @NotNull OpenData empty() {
        return EMPTY;
    }

    /**
     * @param values the values, by key
     * @return the values, without state
     */
    public static @NotNull OpenData of(@NotNull Map<String, String> values) {
        return values.isEmpty() ? EMPTY : new OpenData(values, Map.of());
    }

    /**
     * @return an empty builder
     */
    public static @NotNull Builder builder() {
        return new Builder(Map.of(), Map.of());
    }

    /**
     * @param key a key
     * @return its value, or null when there is none
     */
    @Contract(pure = true)
    public @Nullable String value(@NotNull String key) {
        return this.values.get(key);
    }

    /**
     * @param key   a key
     * @param value its value
     * @return this data with the value set
     */
    @Contract(pure = true)
    public @NotNull OpenData with(@NotNull String key, @NotNull String value) {
        return this.toBuilder().value(key, value).build();
    }

    /**
     * @return true when there is neither value nor state
     */
    @Contract(pure = true)
    public boolean isEmpty() {
        return this.values.isEmpty() && this.state.isEmpty();
    }

    /**
     * @return a builder starting from this data
     */
    @Contract(pure = true)
    public @NotNull Builder toBuilder() {
        return new Builder(this.values, this.state);
    }

    /**
     * Builds an {@link OpenData}.
     */
    public static final class Builder {

        private final Map<String, String> values;
        private final Map<String, String> state;

        private Builder(@NotNull Map<String, String> values, @NotNull Map<String, String> state) {
            this.values = new LinkedHashMap<>(values);
            this.state = new LinkedHashMap<>(state);
        }

        /**
         * @param key   a key, read as {@code %open_<key>%}
         * @param value its value
         * @return this builder
         */
        public @NotNull Builder value(@NotNull String key, @NotNull String value) {
            this.values.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
            return this;
        }

        /**
         * @param values values to add, by key
         * @return this builder
         */
        public @NotNull Builder values(@NotNull Map<String, String> values) {
            values.forEach(this::value);
            return this;
        }

        /**
         * @param key   a key of the dialog canvas state, read as {@code %canvas_<key>%}
         * @param value its initial value
         * @return this builder
         */
        public @NotNull Builder state(@NotNull String key, @NotNull String value) {
            this.state.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
            return this;
        }

        public @NotNull OpenData build() {
            return this.values.isEmpty() && this.state.isEmpty() ? EMPTY : new OpenData(this.values, this.state);
        }
    }
}
