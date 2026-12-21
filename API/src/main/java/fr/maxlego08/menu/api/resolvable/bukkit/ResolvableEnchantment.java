package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * An enchantment, given by its registry key (case-insensitive) or a placeholder expression; an unknown key resolves to
 * null.
 */
public final class ResolvableEnchantment extends ParsableResolvable<Enchantment> {

    private ResolvableEnchantment(@Nullable Enchantment resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed enchantment.
     *
     * @param value the enchantment
     * @return the resolvable
     */
    public static @NotNull ResolvableEnchantment of(@NotNull Enchantment value) {
        return new ResolvableEnchantment(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, looked up in the registry at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableEnchantment of(@NotNull String expression) {
        return new ResolvableEnchantment(null, expression);
    }

    /**
     * Reads a configured string: an expression when it contains {@code %} or is not a known key, a fixed enchantment
     * otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableEnchantment auto(@NotNull String value) {
        if (value.contains("%")) {
            return new ResolvableEnchantment(null, value);
        }
        return auto(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
            return k != null ? Registry.ENCHANTMENT.getOrThrow(k) : null;
        }, ResolvableEnchantment::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableEnchantment autoOrNull(@Nullable String value) {
        return autoOrNull(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
            return k != null ? Registry.ENCHANTMENT.getOrThrow(k) : null;
        }, ResolvableEnchantment::new);
    }

    @Override
    protected @Nullable Enchantment parse(@NotNull String value) {
        try {
            NamespacedKey key = NamespacedKey.fromString(value.toLowerCase(Locale.ROOT));
            return key != null ? Registry.ENCHANTMENT.getOrThrow(key) : null;
        } catch (Exception e) {
            return null;
        }
    }
}
