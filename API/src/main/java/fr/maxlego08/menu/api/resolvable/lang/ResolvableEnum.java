package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * An enum constant that may be given as a placeholder expression. Names are matched after trimming, upper-casing and
 * replacing spaces and dashes with underscores; an unknown name resolves to null.
 *
 * @param <E> the enum type
 */
public class ResolvableEnum<E extends Enum<E>> extends ParsableResolvable<E> {
    private final @NotNull Class<E> enumClass;

    /**
     * Creates a resolvable from a constant or an expression; exactly one of them must be non-null.
     *
     * @param enumClass     the enum class
     * @param resolvedValue the constant, or null for an expression
     * @param expression    the expression, or null for a constant
     */
    protected ResolvableEnum(@NotNull Class<E> enumClass, @Nullable E resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
        this.enumClass = enumClass;
    }

    private static @NotNull String normalize(String s) {
        return s.trim()
                .replace(" ", "_")
                .replace("-", "_")
                .toUpperCase(Locale.ROOT);
    }

    /**
     * Creates a resolvable holding a fixed constant.
     *
     * @param enumClass the enum class
     * @param value     the constant
     * @param <E>       the enum type
     * @return the resolvable
     */
    public static @NotNull <E extends Enum<E>> ResolvableEnum<E> of(@NotNull Class<E> enumClass, @NotNull E value) {
        return new ResolvableEnum<>(enumClass, value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, matched to a constant at each build.
     *
     * @param enumClass  the enum class
     * @param expression the expression
     * @param <E>        the enum type
     * @return the resolvable
     */
    public static @NotNull <E extends Enum<E>> ResolvableEnum<E> ofExpression(@NotNull Class<E> enumClass, @NotNull String expression) {
        return new ResolvableEnum<>(enumClass, null, expression);
    }

    /**
     * Reads a configured string: a fixed constant when it names one, an expression otherwise.
     *
     * @param enumClass the enum class
     * @param toResolve the configured string
     * @param <E>       the enum type
     * @return the resolvable
     */
    public static @NotNull <E extends Enum<E>> ResolvableEnum<E> auto(@NotNull Class<E> enumClass, @NotNull String toResolve) {
        if (Resolvable.isExpression(toResolve)) {
            return new ResolvableEnum<>(enumClass, null, toResolve);
        }
        return auto(toResolve, s -> Enum.valueOf(enumClass, normalize(s)), (v, e) -> new ResolvableEnum<>(enumClass, v, e));
    }

    /**
     * Like {@link #auto(Class, String)}, but returns null for a null string.
     *
     * @param enumClass the enum class
     * @param toResolve the configured string, may be null
     * @param <E>       the enum type
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("_, null -> null; _, !null -> !null")
    public static <E extends Enum<E>> ResolvableEnum<E> autoOrNull(@NotNull Class<E> enumClass, @Nullable String toResolve) {
        if (toResolve == null) return null;
        return auto(enumClass, toResolve);
    }

    @Override
    protected @Nullable E parse(@NotNull String value) {
        try {
            return Enum.valueOf(this.enumClass, normalize(value));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
