package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.damage.DamageType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * A damage type tag, given by its key (case-insensitive) or a placeholder expression; an unknown tag resolves to null.
 */
public final class ResolvableDamageTypeTag extends ParsableResolvable<Tag<DamageType>> {

    private ResolvableDamageTypeTag(@Nullable Tag<DamageType> resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed tag.
     *
     * @param value the tag
     * @return the resolvable
     */
    public static @NotNull ResolvableDamageTypeTag of(@NotNull Tag<DamageType> value) {
        return new ResolvableDamageTypeTag(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, looked up as a tag key at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableDamageTypeTag of(@NotNull String expression) {
        return new ResolvableDamageTypeTag(null, expression);
    }

    /**
     * Reads a configured string: an expression when it contains {@code %} or is not a known tag, a fixed tag otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableDamageTypeTag auto(@NotNull String value) {
        if (value.contains("%")) {
            return new ResolvableDamageTypeTag(null, value);
        }
        return auto(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
            return k != null ? Bukkit.getTag("damage-types", k, DamageType.class) : null;
        }, ResolvableDamageTypeTag::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableDamageTypeTag autoOrNull(@Nullable String value) {
        return autoOrNull(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
            return k != null ? Bukkit.getTag("damage-types", k, DamageType.class) : null;
        }, ResolvableDamageTypeTag::new);
    }

    @Override
    protected @Nullable Tag<DamageType> parse(@NotNull String value) {
        NamespacedKey key = NamespacedKey.fromString(value.toLowerCase(Locale.ROOT));
        if (key == null) return null;
        return Bukkit.getTag("damage-types", key, DamageType.class);
    }
}
