package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * An entity type, given by its registry key (case-insensitive) or a placeholder expression; an unknown key resolves to
 * null.
 */
public final class ResolvableEntityType extends ParsableResolvable<EntityType> {

    private ResolvableEntityType(@Nullable EntityType resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed entity type.
     *
     * @param value the entity type
     * @return the resolvable
     */
    public static @NotNull ResolvableEntityType of(@NotNull EntityType value) {
        return new ResolvableEntityType(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, looked up in the registry at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableEntityType of(@NotNull String expression) {
        return new ResolvableEntityType(null, expression);
    }

    /**
     * Reads a configured string: an expression when it contains {@code %} or is not a known key, a fixed entity type
     * otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableEntityType auto(@NotNull String value) {
        if (value.contains("%")) {
            return new ResolvableEntityType(null, value);
        }
        return auto(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
            return k != null ? Registry.ENTITY_TYPE.getOrThrow(k) : null;
        }, ResolvableEntityType::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableEntityType autoOrNull(@Nullable String value) {
        return autoOrNull(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
            return k != null ? Registry.ENTITY_TYPE.getOrThrow(k) : null;
        }, ResolvableEntityType::new);
    }

    @Override
    protected @Nullable EntityType parse(@NotNull String value) {
        try {
            NamespacedKey key = NamespacedKey.fromString(value.toLowerCase(Locale.ROOT));
            return key != null ? Registry.ENTITY_TYPE.getOrThrow(key) : null;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    protected @NotNull Object serializeValue(@NotNull EntityType value) {
        return value.getKey().toString();
    }
}
