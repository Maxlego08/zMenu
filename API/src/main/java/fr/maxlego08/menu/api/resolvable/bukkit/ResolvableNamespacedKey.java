package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * A namespaced key, written {@code namespace:key} (lower-cased; {@code minecraft} when no namespace is given) or as a
 * placeholder expression; an invalid key resolves to null.
 */
public final class ResolvableNamespacedKey extends ParsableResolvable<NamespacedKey> {

    private ResolvableNamespacedKey(@Nullable NamespacedKey resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed key.
     *
     * @param value the key
     * @return the resolvable
     */
    public static ResolvableNamespacedKey of(@NotNull NamespacedKey value) {
        return new ResolvableNamespacedKey(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as a key at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static ResolvableNamespacedKey of(@NotNull String expression) {
        return new ResolvableNamespacedKey(null, expression);
    }

    /**
     * Reads a configured string: a fixed key when it is valid, an expression otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableNamespacedKey auto(@NotNull String value) {
        return auto(value, s -> NamespacedKey.fromString(s.toLowerCase(Locale.ROOT)), ResolvableNamespacedKey::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableNamespacedKey autoOrNull(@Nullable String value) {
        if (value == null) return null;
        return auto(value);
    }

    @Override
    protected @Nullable NamespacedKey parse(@NotNull String value) {
        try {
            return NamespacedKey.fromString(value.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
