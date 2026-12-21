package fr.maxlego08.menu.api.text.placeholder;

import fr.maxlego08.menu.api.ZMenuKeys;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Function;

/**
 * A {@code %zmenu_<name>%} placeholder, registered in {@link fr.maxlego08.menu.api.registry.Registries#PLACEHOLDER}.
 *
 * <p>An {@link Match#EXACT exact} placeholder answers its name only; a {@link Match#PREFIX prefix} one answers every
 * key starting with its name and gets the rest as {@link PlaceholderContext#argument()}. When several prefixes match a
 * key, the longest wins. Build one with {@link #exact(String)} or {@link #prefix(String)}, or implement this interface.</p>
 *
 * <p>Resolved on whatever thread renders the text: keep it thread-safe and fast.</p>
 */
public interface ZMenuPlaceholder extends Keyed {

    /**
     * How a placeholder matches a key.
     */
    enum Match {
        /**
         * The key is the name.
         */
        EXACT,
        /**
         * The key starts with the name; the rest is the argument.
         */
        PREFIX
    }

    /**
     * Returns the name of the placeholder.
     *
     * @return the name, written after {@code zmenu_} ({@code player_page}, {@code pagination_page_})
     */
    @Contract(pure = true)
    @NotNull String name();

    /**
     * Returns how the name matches.
     *
     * @return how the name matches a key
     */
    @Contract(pure = true)
    @NotNull Match match();

    /**
     * Tells whether the placeholder needs a player.
     *
     * @return true when the placeholder has no value without a player: it then gives {@link #withoutPlayer()}
     * without being asked
     */
    @Contract(pure = true)
    boolean needsPlayer();

    /**
     * Returns the value without a player.
     *
     * @return the value given when {@link #needsPlayer()} and there is no player
     */
    @Contract(pure = true)
    @NotNull String withoutPlayer();

    /**
     * Resolves the placeholder.
     *
     * @param context the player and the argument
     * @return the value, {@link PlaceholderValue#none()} to leave the placeholder as written
     */
    @NotNull PlaceholderValue resolve(@NotNull PlaceholderContext context);

    /**
     * The key in {@link fr.maxlego08.menu.api.registry.Registries#PLACEHOLDER}, read from {@link #name()}.
     *
     * @return the key
     */
    @Override
    default @NotNull Key key() {
        return ZMenuKeys.parse(this.name());
    }

    /**
     * Starts building a placeholder of one exact name.
     *
     * @param name the name, written after {@code zmenu_}
     * @return a builder of a placeholder answering this name only
     */
    static @NotNull Builder exact(@NotNull String name) {
        return new Builder(name, Match.EXACT);
    }

    /**
     * Starts building a placeholder answering a prefix.
     *
     * @param name the start of the keys, written after {@code zmenu_} (usually ending with {@code _})
     * @return a builder of a placeholder answering every key starting with this name
     */
    static @NotNull Builder prefix(@NotNull String name) {
        return new Builder(name, Match.PREFIX);
    }

    /**
     * Builds a {@link ZMenuPlaceholder}: choose whether it needs a player, then give how it is resolved.
     */
    final class Builder {

        private final String name;
        private final Match match;
        private boolean needsPlayer;
        private String withoutPlayer = "";

        private Builder(@NotNull String name, @NotNull Match match) {
            this.name = Objects.requireNonNull(name, "name");
            this.match = match;
        }

        /**
         * The placeholder needs a player, and gives {@code value} without one.
         *
         * @param value the value without a player
         * @return this builder
         */
        @Contract("_ -> this")
        public @NotNull Builder withoutPlayer(@NotNull String value) {
            this.needsPlayer = true;
            this.withoutPlayer = Objects.requireNonNull(value, "value");
            return this;
        }

        /**
         * Builds the placeholder from a resolver giving any kind of value; a null value is read as
         * {@link PlaceholderValue#none()}.
         *
         * @param resolver gives the value
         * @return the placeholder
         */
        public @NotNull ZMenuPlaceholder resolve(@NotNull Function<PlaceholderContext, PlaceholderValue> resolver) {
            Objects.requireNonNull(resolver, "resolver");
            return new BuiltPlaceholder(this.name, this.match, this.needsPlayer, this.withoutPlayer, context -> {
                PlaceholderValue value = resolver.apply(context);
                return value == null ? PlaceholderValue.none() : value;
            });
        }

        /**
         * Builds the placeholder from a resolver giving formatted text.
         *
         * @param resolver gives formatted text, or null for no value
         * @return the placeholder
         */
        public @NotNull ZMenuPlaceholder text(@NotNull Function<PlaceholderContext, @Nullable String> resolver) {
            Objects.requireNonNull(resolver, "resolver");
            return this.resolve(context -> PlaceholderValue.text(resolver.apply(context)));
        }

        /**
         * Builds the placeholder from a resolver giving plain text.
         *
         * @param resolver gives text shown as written (what a player typed), or null for no value
         * @return the placeholder
         */
        public @NotNull ZMenuPlaceholder plain(@NotNull Function<PlaceholderContext, @Nullable String> resolver) {
            Objects.requireNonNull(resolver, "resolver");
            return this.resolve(context -> PlaceholderValue.plain(resolver.apply(context)));
        }

        /**
         * Builds the placeholder from a resolver giving a component.
         *
         * @param resolver gives a component, or null for no value
         * @return the placeholder
         */
        public @NotNull ZMenuPlaceholder component(@NotNull Function<PlaceholderContext, @Nullable Component> resolver) {
            Objects.requireNonNull(resolver, "resolver");
            return this.resolve(context -> PlaceholderValue.component(resolver.apply(context)));
        }
    }
}
