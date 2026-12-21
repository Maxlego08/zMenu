package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.StringJoiner;

/**
 * A long array written comma separated ({@code 1,2,3}), that may be given as a placeholder expression; a rendered
 * expression with a part that is not a long resolves to null.
 */
public final class ResolvableLongArray extends ParsableResolvable<long[]> {

    private ResolvableLongArray(@Nullable long[] resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed array.
     *
     * @param value the array
     * @return the resolvable
     */
    public static @NotNull ResolvableLongArray of(@NotNull long[] value) {
        return new ResolvableLongArray(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as a comma separated array at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableLongArray of(@NotNull String expression) {
        return new ResolvableLongArray(null, expression);
    }

    /**
     * Reads a configured string: a fixed array when it parses, an expression otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableLongArray auto(@NotNull String value) {
        return auto(value, ResolvableLongArray::parseArray, ResolvableLongArray::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableLongArray autoOrNull(@Nullable String value) {
        return autoOrNull(value, ResolvableLongArray::parseArray, ResolvableLongArray::new);
    }

    @Override
    protected long @Nullable [] parse(@NotNull String value) {
        try {
            return parseArray(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Writes the longs comma separated ({@code 1,2,3}), the form {@link #auto(String)} reads.
     */
    @Override
    protected @NotNull Object serializeValue(long @NotNull [] value) {
        StringJoiner joiner = new StringJoiner(",");
        for (long l : value) {
            joiner.add(String.valueOf(l));
        }
        return joiner.toString();
    }

    private static long @Nullable [] parseArray(@NotNull String value) {
        String[] parts = value.split(",");
        long[] arr = new long[parts.length];
        for (int i = 0; i < parts.length; i++) {
            arr[i] = Long.parseLong(parts[i].trim());
        }
        return arr;
    }
}
