package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A long that may be given as a placeholder expression; a rendered expression that is not a long resolves to null.
 */
public final class ResolvableLong extends ParsableResolvable<Long> {

    private ResolvableLong(@Nullable Long resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed long.
     *
     * @param value the long
     * @return the resolvable
     */
    public static @NotNull ResolvableLong of(long value) {
        return new ResolvableLong(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as a long at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableLong of(@NotNull String expression) {
        return new ResolvableLong(null, expression);
    }

    /**
     * Reads a configured string: a fixed long when it parses, an expression otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableLong auto(@NotNull String value) {
        return auto(value, Long::parseLong, ResolvableLong::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableLong autoOrNull(@Nullable String value) {
        return autoOrNull(value, Long::parseLong, ResolvableLong::new);
    }

    /**
     * Reads a map entry: a number is held as a long, a string as an expression.
     *
     * @param map          the configuration map
     * @param key          the entry key
     * @param defaultValue used when the entry is missing or of another type, may be null
     * @return the resolvable, or null when the entry is missing and there is no default
     */
    @Nullable
    @Contract("_, _, !null -> !null")
    public static ResolvableLong of(@NotNull Map<String, Object> map, @NotNull String key, @Nullable Long defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number number) {
            return new ResolvableLong(number.longValue(), null);
        } else if (value instanceof String strValue) {
            return new ResolvableLong(null, strValue);
        } else {
            return defaultValue != null ? new ResolvableLong(defaultValue, null) : null;
        }
    }

    @Override
    protected @Nullable Long parse(@NotNull String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
