package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.damage.DamageType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * A damage type, given by its registry key (case-insensitive) or a placeholder expression; an unknown key resolves to
 * null.
 */
public final class ResolvableDamageType extends ParsableResolvable<DamageType> {

    private ResolvableDamageType(@Nullable DamageType resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed damage type.
     *
     * @param value the damage type
     * @return the resolvable
     */
    public static @NotNull ResolvableDamageType of(@NotNull DamageType value) {
        return new ResolvableDamageType(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, looked up in the registry at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableDamageType of(@NotNull String expression) {
        return new ResolvableDamageType(null, expression);
    }

    /**
     * Reads a configured string: an expression when it contains {@code %} or is not a known key, a fixed damage type
     * otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableDamageType auto(@NotNull String value) {
        if (value.contains("%")) {
            return new ResolvableDamageType(null, value);
        }
        return auto(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
            return k != null ? Registry.DAMAGE_TYPE.getOrThrow(k) : null;
        }, ResolvableDamageType::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableDamageType autoOrNull(@Nullable String value) {
        return autoOrNull(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
            return k != null ? Registry.DAMAGE_TYPE.getOrThrow(k) : null;
        }, ResolvableDamageType::new);
    }

    @Override
    protected @Nullable DamageType parse(@NotNull String value) {
        try {
            NamespacedKey key = NamespacedKey.fromString(value.toLowerCase(Locale.ROOT));
            return key != null ? Registry.DAMAGE_TYPE.getOrThrow(key) : null;
        } catch (Exception e) {
            return null;
        }
    }
}
