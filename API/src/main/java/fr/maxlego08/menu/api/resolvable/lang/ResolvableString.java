package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A string that may hold placeholders, rendered for each build.
 */
public final class ResolvableString extends ParsableResolvable<String> {

    private ResolvableString(@Nullable String resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed string, never rendered.
     *
     * @param value the string
     * @return the resolvable
     */
    public static @NotNull ResolvableString of(@NotNull String value) {
        return new ResolvableString(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, rendered at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableString ofExpression(@NotNull String expression) {
        return new ResolvableString(null, expression);
    }

    /**
     * Reads a configured string: an expression when it contains placeholders, a fixed string otherwise.
     *
     * @param toResolve the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableString auto(@NotNull String toResolve) {
        if (Resolvable.isExpression(toResolve)) {
            return new ResolvableString(null, toResolve);
        }
        return new ResolvableString(toResolve, null);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param toResolve the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableString autoOrNull(@Nullable String toResolve) {
        if (toResolve == null) return null;
        return auto(toResolve);
    }

    /**
     * Reads a map entry through {@link #auto(String)}.
     *
     * @param map          the configuration map
     * @param key          the entry key
     * @param defaultValue used as a fixed string when the entry is missing or not a string, may be null
     * @return the resolvable, or null when the entry is missing and there is no default
     */
    @Nullable
    @Contract("_, _, !null -> !null")
    public static ResolvableString of(@NotNull Map<String, Object> map, @NotNull String key, @Nullable String defaultValue) {
        Object value = map.get(key);
        if (value instanceof String strValue) {
            return auto(strValue);
        }
        return defaultValue != null ? new ResolvableString(defaultValue, null) : null;
    }

    @Override
    protected @Nullable String parse(@NotNull String value) {
        return value;
    }
}
