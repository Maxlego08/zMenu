package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A short that may be given as a placeholder expression; a rendered expression that is not a short resolves to null.
 */
public final class ResolvableShort extends ParsableResolvable<Short> {

    private ResolvableShort(@Nullable Short resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed short.
     *
     * @param value the short
     * @return the resolvable
     */
    public static @NotNull ResolvableShort of(short value) {
        return new ResolvableShort(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as a short at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableShort of(@NotNull String expression) {
        return new ResolvableShort(null, expression);
    }

    /**
     * Reads a configured string: a fixed short when it parses, an expression otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableShort auto(@NotNull String value) {
        return auto(value, Short::parseShort, ResolvableShort::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableShort autoOrNull(@Nullable String value) {
        return autoOrNull(value, Short::parseShort, ResolvableShort::new);
    }

    /**
     * Reads a map entry: a number is held as a short, a string as an expression.
     *
     * @param map          the configuration map
     * @param key          the entry key
     * @param defaultValue used when the entry is missing or of another type, may be null
     * @return the resolvable, or null when the entry is missing and there is no default
     */
    @Nullable
    @Contract("_, _, !null -> !null")
    public static ResolvableShort of(@NotNull Map<String, Object> map, @NotNull String key, @Nullable Short defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number number) {
            return new ResolvableShort(number.shortValue(), null);
        } else if (value instanceof String strValue) {
            return new ResolvableShort(null, strValue);
        } else {
            return defaultValue != null ? new ResolvableShort(defaultValue, null) : null;
        }
    }

    @Override
    protected @Nullable Short parse(@NotNull String value) {
        try {
            return Short.parseShort(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
