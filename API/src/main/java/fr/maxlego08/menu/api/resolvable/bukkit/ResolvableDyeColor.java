package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

/**
 * A dye color, read like a {@link ResolvableColor} (name, hex, {@code r, g, b}...) and matched to the dye with exactly
 * that color; a color that is no dye's resolves to null.
 */
public final class ResolvableDyeColor extends ResolvableEnum<DyeColor> {

    private ResolvableDyeColor(@Nullable DyeColor resolvedValue, @Nullable String expression) {
        super(DyeColor.class, resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed dye color.
     *
     * @param value the dye color
     * @return the resolvable
     */
    public static @NotNull ResolvableDyeColor of(@NotNull DyeColor value) {
        return new ResolvableDyeColor(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableDyeColor of(@NotNull String expression) {
        return new ResolvableDyeColor(null, expression);
    }

    /**
     * Reads a configured string: an expression when it contains placeholders, a fixed dye color otherwise.
     *
     * @param toResolve the configured string
     * @return the resolvable
     * @throws IllegalArgumentException when the string is not an expression and is no dye color
     */
    public static @NotNull ResolvableDyeColor auto(@NotNull String toResolve) {
        if (Resolvable.isExpression(toResolve)) {
            return ResolvableDyeColor.of(toResolve);
        }
        DyeColor color = parseColor(toResolve);
        if (color == null) {
            throw new IllegalArgumentException("Invalid color value: " + toResolve);
        }
        return new ResolvableDyeColor(color, null);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param toResolve the configured string, may be null
     * @return the resolvable, or null
     * @throws IllegalArgumentException when the string is not an expression and is no dye color
     */
    @Contract("null -> null; !null -> !null")
    public static @org.jetbrains.annotations.Nullable ResolvableDyeColor autoOrNull(@Nullable String toResolve) {
        if (toResolve == null) {
            return null;
        }
        return auto(toResolve);
    }

    /**
     * Reads a configured value: a string through {@link #autoOrNull(String)}, any other value through
     * {@link ResolvableColor#parseColor}.
     *
     * @param toResolve the configured value, may be null
     * @return the resolvable, or null when the value is null or a non-string that is no dye color
     */
    public static @Nullable ResolvableDyeColor autoOrNull(@Nullable Object toResolve) {
        if (toResolve == null) {
            return null;
        }
        if (toResolve instanceof String str) {
            return autoOrNull(str);
        }
        DyeColor color = parseColor(toResolve);
        if (color == null) {
            return null;
        }
        return new ResolvableDyeColor(color, null);
    }

    @Override
    protected @Nullable DyeColor parse(@NotNull String value) {
        return parseColor(value);
    }

    @Override
    protected @NotNull Object serializeValue(@NotNull DyeColor value) {
        return ResolvableColor.toHex(value.getColor());
    }

    private static @org.jetbrains.annotations.Nullable DyeColor parseColor(@NotNull Object value) {
        Color color = ResolvableColor.parseColor(value);
        if (color == null) {
            return null;
        }
        return DyeColor.getByColor(color);
    }
}
