package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;

/**
 * A UUID that may be given as a placeholder expression; a rendered expression that is not a UUID resolves to null.
 */
public final class ResolvableUUID extends ParsableResolvable<UUID> {

    private ResolvableUUID(@Nullable UUID resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed UUID.
     *
     * @param value the UUID
     * @return the resolvable
     */
    public static @NotNull ResolvableUUID of(@NotNull UUID value) {
        return new ResolvableUUID(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as a UUID at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableUUID of(@NotNull String expression) {
        return new ResolvableUUID(null, expression);
    }

    /**
     * Reads a configured string: a fixed UUID when it parses, an expression otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableUUID auto(@NotNull String value) {
        return auto(value, UUID::fromString, ResolvableUUID::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableUUID autoOrNull(@Nullable String value) {
        return autoOrNull(value, UUID::fromString, ResolvableUUID::new);
    }

    /**
     * Reads a map entry: a {@link UUID} is held as is, a string as an expression.
     *
     * @param map          the configuration map
     * @param key          the entry key
     * @param defaultValue used when the entry is missing or of another type, may be null
     * @return the resolvable, or null when the entry is missing and there is no default
     */
    @Nullable
    @Contract("_, _, !null -> !null")
    public static ResolvableUUID of(@NotNull Map<String, Object> map, @NotNull String key, @Nullable UUID defaultValue) {
        Object value = map.get(key);
        if (value instanceof UUID uuidValue) {
            return new ResolvableUUID(uuidValue, null);
        } else if (value instanceof String strValue) {
            return new ResolvableUUID(null, strValue);
        } else {
            return defaultValue != null ? new ResolvableUUID(defaultValue, null) : null;
        }
    }

    @Override
    protected @Nullable UUID parse(@NotNull String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    protected @NotNull Object serializeValue(@NotNull UUID value) {
        return value.toString();
    }
}
