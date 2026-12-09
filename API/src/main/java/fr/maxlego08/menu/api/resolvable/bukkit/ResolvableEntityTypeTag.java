package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * An entity type tag, given by its key (case-insensitive) or a placeholder expression; an unknown tag resolves to null.
 */
public final class ResolvableEntityTypeTag extends ParsableResolvable<Tag<EntityType>> {

    private ResolvableEntityTypeTag(@Nullable Tag<EntityType> resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed tag.
     *
     * @param value the tag
     * @return the resolvable
     */
    public static @NotNull ResolvableEntityTypeTag of(@NotNull Tag<EntityType> value) {
        return new ResolvableEntityTypeTag(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, looked up as a tag key at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableEntityTypeTag of(@NotNull String expression) {
        return new ResolvableEntityTypeTag(null, expression);
    }

    /**
     * Reads a configured string: an expression when it contains {@code %} or is not a known tag, a fixed tag otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableEntityTypeTag auto(@NotNull String value) {
        if (value.contains("%")) {
            return new ResolvableEntityTypeTag(null, value);
        }
        return auto(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
            return k != null ? Bukkit.getTag("entity-types", k, EntityType.class) : null;
        }, ResolvableEntityTypeTag::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableEntityTypeTag autoOrNull(@Nullable String value) {
        return autoOrNull(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
            return k != null ? Bukkit.getTag("entity-types", k, EntityType.class) : null;
        }, ResolvableEntityTypeTag::new);
    }

    @Override
    protected @Nullable Tag<EntityType> parse(@NotNull String value) {
        NamespacedKey key = NamespacedKey.fromString(value.toLowerCase(Locale.ROOT));
        if (key == null) return null;
        return Bukkit.getTag("entity-types", key, EntityType.class);
    }
}
