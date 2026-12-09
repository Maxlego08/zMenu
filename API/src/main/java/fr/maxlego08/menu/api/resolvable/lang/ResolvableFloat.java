package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A float that may be given as a placeholder expression; a rendered expression that is not a number resolves to null.
 */
public final class ResolvableFloat extends ParsableResolvable<Float> {

    private ResolvableFloat(@Nullable Float resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed float.
     *
     * @param value the float
     * @return the resolvable
     */
    public static @NotNull ResolvableFloat of(float value) {
        return new ResolvableFloat(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as a float at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableFloat of(@NotNull String expression) {
        return new ResolvableFloat(null, expression);
    }

    /**
     * Reads a configured string: a fixed float when it parses, an expression otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableFloat auto(@NotNull String value) {
        return auto(value, Float::parseFloat, ResolvableFloat::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableFloat autoOrNull(@Nullable String value) {
        return autoOrNull(value, Float::parseFloat, ResolvableFloat::new);
    }

    /**
     * Reads a map entry: a number is held as a float, a string as an expression.
     *
     * @param map          the configuration map
     * @param key          the entry key
     * @param defaultValue used when the entry is missing or of another type, may be null
     * @return the resolvable, or null when the entry is missing and there is no default
     */
    @Nullable
    @Contract("_, _, !null -> !null")
    public static ResolvableFloat of(@NotNull Map<String, Object> map, @NotNull String key, @Nullable Float defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number number) {
            return new ResolvableFloat(number.floatValue(), null);
        } else if (value instanceof String strValue) {
            return new ResolvableFloat(null, strValue);
        } else {
            return defaultValue != null ? new ResolvableFloat(defaultValue, null) : null;
        }
    }

    @Override
    protected @Nullable Float parse(@NotNull String value) {
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}