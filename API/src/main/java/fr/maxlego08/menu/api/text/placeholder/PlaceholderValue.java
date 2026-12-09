package fr.maxlego08.menu.api.text.placeholder;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * What a {@link ZMenuPlaceholder} gives for a key: formatted text, text shown as written, a component, or nothing.
 */
public sealed interface PlaceholderValue {

    /**
     * Formatted text: MiniMessage tags and legacy codes in it are read, as every placeholder value was before.
     *
     * @param formatted the text, or null for {@link #none()}
     * @return the value
     */
    static @NotNull PlaceholderValue text(@Nullable String formatted) {
        return formatted == null ? None.INSTANCE : new Text(formatted);
    }

    /**
     * Text shown exactly as written, never read as MiniMessage or legacy codes: for what a player typed.
     *
     * @param raw the text, or null for {@link #none()}
     * @return the value
     */
    static @NotNull PlaceholderValue plain(@Nullable String raw) {
        return raw == null ? None.INSTANCE : new Plain(raw);
    }

    /**
     * A component, inserted with its own style.
     *
     * @param component the component, or null for {@link #none()}
     * @return the value
     */
    static @NotNull PlaceholderValue component(@Nullable Component component) {
        return component == null ? None.INSTANCE : new ComponentValue(component);
    }

    /**
     * No value: the placeholder is left as written.
     *
     * @return the value
     */
    static @NotNull PlaceholderValue none() {
        return None.INSTANCE;
    }

    /**
     * The value as a string, for what only takes text (PlaceholderAPI, commands): a component is written with
     * {@code §} codes.
     *
     * @return the text, or null for {@link #none()}
     */
    @Nullable String asText();

    /**
     * Formatted text, read by the text engine.
     *
     * @param value the formatted text
     */
    record Text(@NotNull String value) implements PlaceholderValue {

        /**
         * Creates the value.
         *
         * @param value the formatted text
         */
        public Text {
            Objects.requireNonNull(value, "value");
        }

        @Override
        public @NotNull String asText() {
            return this.value;
        }
    }

    /**
     * Plain text, shown as written.
     *
     * @param value the text as written
     */
    record Plain(@NotNull String value) implements PlaceholderValue {

        /**
         * Creates the value.
         *
         * @param value the text as written
         */
        public Plain {
            Objects.requireNonNull(value, "value");
        }

        @Override
        public @NotNull String asText() {
            return this.value;
        }
    }

    /**
     * A component, inserted as it is.
     *
     * @param component the component
     */
    record ComponentValue(@NotNull Component component) implements PlaceholderValue {

        /**
         * Creates the value.
         *
         * @param component the component
         */
        public ComponentValue {
            Objects.requireNonNull(component, "component");
        }

        @Override
        public @NotNull String asText() {
            return LegacyComponentSerializer.legacySection().serialize(this.component);
        }
    }

    /**
     * No value.
     */
    final class None implements PlaceholderValue {

        private static final None INSTANCE = new None();

        private None() {
        }

        @Override
        public @Nullable String asText() {
            return null;
        }

        @Override
        public String toString() {
            return "PlaceholderValue.None";
        }
    }
}
