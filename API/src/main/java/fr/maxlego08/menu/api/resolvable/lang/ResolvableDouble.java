package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A double that may be given as a placeholder expression; a rendered expression that is not a number resolves to null.
 */
public final class ResolvableDouble extends ParsableResolvable<Double> {

    private ResolvableDouble(@Nullable Double resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed double.
     *
     * @param value the double
     * @return the resolvable
     */
    public static @NotNull ResolvableDouble of(double value) {
        return new ResolvableDouble(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as a double at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableDouble of(@NotNull String expression) {
        return new ResolvableDouble(null, expression);
    }

    /**
     * Reads a configured string: a fixed double when it parses, an expression otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableDouble auto(@NotNull String value) {
        return auto(value, Double::parseDouble, ResolvableDouble::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableDouble autoOrNull(@Nullable String value) {
        return autoOrNull(value, Double::parseDouble, ResolvableDouble::new);
    }

    /**
     * Reads a map entry: a number is held as a double, a string as an expression.
     *
     * @param map          the configuration map
     * @param key          the entry key
     * @param defaultValue used when the entry is missing or of another type, may be null
     * @return the resolvable, or null when the entry is missing and there is no default
     */
    @Nullable
    @Contract("_, _, !null -> !null")
    public static ResolvableDouble of(@NotNull Map<String, Object> map, @NotNull String key, @Nullable Double defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number number) {
            return new ResolvableDouble(number.doubleValue(), null);
        } else if (value instanceof String strValue) {
            return new ResolvableDouble(null, strValue);
        } else {
            return defaultValue != null ? new ResolvableDouble(defaultValue, null) : null;
        }
    }

    @Override
    protected @Nullable Double parse(@NotNull String value) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
