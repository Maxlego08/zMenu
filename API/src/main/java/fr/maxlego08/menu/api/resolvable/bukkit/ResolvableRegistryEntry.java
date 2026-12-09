package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Function;

/**
 * A keyed value looked up by key (lower-cased) through a resolver function; an unknown key resolves to null.
 * {@link ResolvableRegistry} builds these for Paper registries.
 *
 * @param <T> the value type
 */
public final class ResolvableRegistryEntry<T extends Keyed> extends ParsableResolvable<T> {

    private final @NotNull Function<NamespacedKey, @Nullable T> resolver;

    private ResolvableRegistryEntry(
            @Nullable T resolvedValue,
            @Nullable String expression,
            @NotNull Function<NamespacedKey, @Nullable T> resolver
    ) {
        super(resolvedValue, expression);
        this.resolver = resolver;
    }

    @Override
    protected @Nullable T parse(@NotNull String value) {
        NamespacedKey key = NamespacedKey.fromString(value.toLowerCase(Locale.ROOT));
        if (key == null) return null;
        try {
            return this.resolver.apply(key);
        } catch (Exception e) {
            return null;
        }
    }

    // -- Builders --

    /**
     * Creates a resolvable holding a fixed value.
     *
     * @param value    the value
     * @param resolver looks a key up, returns null when unknown
     * @param <T>      the value type
     * @return the resolvable
     */
    @NotNull
    public static <T extends Keyed> ResolvableRegistryEntry<T> ofValue(
            @NotNull T value,
            @NotNull Function<NamespacedKey, @Nullable T> resolver
    ) {
        return new ResolvableRegistryEntry<>(value, null, resolver);
    }

    /**
     * Creates a resolvable holding a placeholder expression, looked up at each build.
     *
     * @param expression the expression
     * @param resolver   looks a key up, returns null when unknown
     * @param <T>        the value type
     * @return the resolvable
     */
    @NotNull
    public static <T extends Keyed> ResolvableRegistryEntry<T> ofExpression(
            @NotNull String expression,
            @NotNull Function<NamespacedKey, @Nullable T> resolver
    ) {
        return new ResolvableRegistryEntry<>(null, expression, resolver);
    }

    /**
     * Reads a configured string: a fixed value when it is a known key, an expression otherwise.
     *
     * @param value    the configured string
     * @param resolver looks a key up, returns null when unknown
     * @param <T>      the value type
     * @return the resolvable
     */
    @NotNull
    public static <T extends Keyed> ResolvableRegistryEntry<T> auto(
            @NotNull String value,
            @NotNull Function<NamespacedKey, @Nullable T> resolver
    ) {
        NamespacedKey key = NamespacedKey.fromString(value.toLowerCase(Locale.ROOT));
        if (key != null) {
            try {
                T resolved = resolver.apply(key);
                if (resolved != null) return ofValue(resolved, resolver);
            } catch (Exception ignored) {}
        }
        return ofExpression(value, resolver);
    }

    /**
     * Like {@link #auto(String, Function)}, but returns null for a null string.
     *
     * @param value    the configured string, may be null
     * @param resolver looks a key up, returns null when unknown
     * @param <T>      the value type
     * @return the resolvable, or null
     */
    @Nullable
    public static <T extends Keyed> ResolvableRegistryEntry<T> autoOrNull(
            @Nullable String value,
            @NotNull Function<NamespacedKey, @Nullable T> resolver
    ) {
        if (value == null) return null;
        return auto(value, resolver);
    }
}