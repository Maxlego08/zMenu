package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * An integer that may be given as a placeholder expression; a rendered expression that is not an integer resolves to null.
 */
public final class ResolvableInt extends ParsableResolvable<Integer> {

    private ResolvableInt(@Nullable Integer resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed integer.
     *
     * @param value the integer
     * @return the resolvable
     */
    public static @NotNull ResolvableInt of(int value) {
        return new ResolvableInt(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as an integer at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableInt of(@NotNull String expression) {
        return new ResolvableInt(null, expression);
    }

    /**
     * Reads a configured string: a fixed integer when it parses, an expression otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableInt auto(@NotNull String value) {
        return auto(value, Integer::parseInt, ResolvableInt::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableInt autoOrNull(@Nullable String value) {
        return autoOrNull(value, Integer::parseInt, ResolvableInt::new);
    }

    /**
     * Reads a map entry: an {@link Integer} is held as is, a string as an expression.
     *
     * @param map          the configuration map
     * @param key          the entry key
     * @param defaultValue used when the entry is missing or of another type, may be null
     * @return the resolvable, or null when the entry is missing and there is no default
     */
    @Contract("_, _, _ -> !null")
    public static @Nullable ResolvableInt of(@NotNull Map<String, Object> map, @NotNull String key, @Nullable Integer defaultValue) {
        Object value = map.get(key);
        if (value instanceof Integer intValue) {
            return new ResolvableInt(intValue, null);
        } else if (value instanceof String strValue) {
            return new ResolvableInt(null, strValue);
        } else {
            return defaultValue != null ? new ResolvableInt(defaultValue, null) : null;
        }

    }

    @Override
    protected @Nullable Integer parse(@NotNull String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
