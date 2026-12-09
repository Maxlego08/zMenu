package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A byte that may be given as a placeholder expression; a rendered expression that is not a byte resolves to null.
 */
public final class ResolvableByte extends ParsableResolvable<Byte> {

    private ResolvableByte(@Nullable Byte resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed byte.
     *
     * @param value the byte
     * @return the resolvable
     */
    public static @NotNull ResolvableByte of(byte value) {
        return new ResolvableByte(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as a byte at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableByte of(@NotNull String expression) {
        return new ResolvableByte(null, expression);
    }

    /**
     * Reads a configured string: a fixed byte when it parses, an expression otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableByte auto(@NotNull String value) {
        return auto(value, Byte::parseByte, ResolvableByte::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableByte autoOrNull(@Nullable String value) {
        return autoOrNull(value, Byte::parseByte, ResolvableByte::new);
    }

    /**
     * Reads a map entry: a number is held as a byte, a string as an expression.
     *
     * @param map          the configuration map
     * @param key          the entry key
     * @param defaultValue used when the entry is missing or of another type, may be null
     * @return the resolvable, or null when the entry is missing and there is no default
     */
    @Nullable
    @Contract("_, _, !null -> !null")
    public static ResolvableByte of(@NotNull Map<String, Object> map, @NotNull String key, @Nullable Byte defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number number) {
            return new ResolvableByte(number.byteValue(), null);
        } else if (value instanceof String strValue) {
            return new ResolvableByte(null, strValue);
        } else {
            return defaultValue != null ? new ResolvableByte(defaultValue, null) : null;
        }
    }

    @Override
    protected @Nullable Byte parse(@NotNull String value) {
        try {
            return Byte.parseByte(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
