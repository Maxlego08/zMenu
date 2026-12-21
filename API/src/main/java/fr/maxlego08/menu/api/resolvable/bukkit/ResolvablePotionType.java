package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.potion.PotionType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A potion type, given by its registry key or a placeholder expression; an unknown key resolves to null.
 */
public final class ResolvablePotionType extends ParsableResolvable<PotionType> {

    private ResolvablePotionType(@Nullable PotionType resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed potion type.
     *
     * @param value the potion type
     * @return the resolvable
     */
    public static @NotNull ResolvablePotionType of(@NotNull PotionType value) {
        return new ResolvablePotionType(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, looked up in the registry at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvablePotionType of(@NotNull String expression) {
        return new ResolvablePotionType(null, expression);
    }

    /**
     * Reads a configured string: an expression when it contains {@code %} or is not a known key, a fixed potion type
     * otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvablePotionType auto(@NotNull String value) {
        if (value.contains("%")) {
            return new ResolvablePotionType(null, value);
        }
        return auto(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s);
            return k != null ? Registry.POTION.getOrThrow(k) : null;
        }, ResolvablePotionType::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvablePotionType autoOrNull(@Nullable String value) {
        return autoOrNull(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s);
            return k != null ? Registry.POTION.getOrThrow(k) : null;
        }, ResolvablePotionType::new);
    }

    @Override
    protected @Nullable PotionType parse(@NotNull String value) {
        try {
            NamespacedKey key = NamespacedKey.fromString(value);
            return key != null ? Registry.POTION.getOrThrow(key) : null;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    protected @NotNull Object serializeValue(@NotNull PotionType value) {
        return value.getKey().toString();
    }
}
