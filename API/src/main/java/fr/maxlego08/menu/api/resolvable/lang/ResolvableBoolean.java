package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A boolean that may be given as a placeholder expression; a rendered expression is true only when it equals
 * {@code true}, ignoring case.
 */
public final class ResolvableBoolean extends ParsableResolvable<Boolean> {

    private ResolvableBoolean(@Nullable Boolean resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed boolean.
     *
     * @param value the boolean
     * @return the resolvable
     */
    public static @NotNull ResolvableBoolean of(boolean value) {
        return new ResolvableBoolean(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as a boolean at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableBoolean of(@NotNull String expression) {
        return new ResolvableBoolean(null, expression);
    }

    /**
     * Reads a configured string: an expression when it contains placeholders, a fixed boolean otherwise (any text
     * other than {@code true} is false).
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableBoolean auto(@NotNull String value) {
        return auto(value, Boolean::parseBoolean, ResolvableBoolean::new);
    }

    /**
     * Like {@link #auto(String)}, but holds the default value for a null string.
     *
     * @param value        the configured string, may be null
     * @param defaultValue the value used when the string is null
     * @return the resolvable
     */
    public static @NotNull ResolvableBoolean auto(@Nullable String value, @NotNull Boolean defaultValue) {
        return auto(value, defaultValue, Boolean::parseBoolean, ResolvableBoolean::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableBoolean autoOrNull(@Nullable String value) {
        return autoOrNull(value, Boolean::parseBoolean, ResolvableBoolean::new);
    }

    /**
     * Reads a map entry: a {@link Boolean} is held as is, a string as an expression.
     *
     * @param map          the configuration map
     * @param key          the entry key
     * @param defaultValue used when the entry is missing or of another type, may be null
     * @return the resolvable, or null when the entry is missing and there is no default
     */
    @Contract("_, _, !null -> !null")
    public static @Nullable ResolvableBoolean of(@NotNull java.util.Map<String, Object> map, @NotNull String key, @Nullable Boolean defaultValue) {
        Object value = map.get(key);
        if (value instanceof Boolean boolValue) {
            return new ResolvableBoolean(boolValue, null);
        } else if (value instanceof String strValue) {
            return new ResolvableBoolean(null, strValue);
        } else {
            return defaultValue != null ? new ResolvableBoolean(defaultValue, null) : null;
        }
    }

    @Override
    protected @Nullable Boolean parse(@NotNull String value) {
        return Boolean.parseBoolean(value);
    }
}
