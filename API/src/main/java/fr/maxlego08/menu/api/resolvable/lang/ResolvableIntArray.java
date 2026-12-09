package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.StringJoiner;

/**
 * An int array written comma separated ({@code 1,2,3}), that may be given as a placeholder expression; a rendered
 * expression with a part that is not an int resolves to null.
 */
public final class ResolvableIntArray extends ParsableResolvable<int[]> {

    private ResolvableIntArray(@Nullable int[] resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed array.
     *
     * @param value the array
     * @return the resolvable
     */
    public static @NotNull ResolvableIntArray of(@NotNull int[] value) {
        return new ResolvableIntArray(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as a comma separated array at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableIntArray of(@NotNull String expression) {
        return new ResolvableIntArray(null, expression);
    }

    /**
     * Reads a configured string: a fixed array when it parses, an expression otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableIntArray auto(@NotNull String value) {
        return auto(value, ResolvableIntArray::parseArray, ResolvableIntArray::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableIntArray autoOrNull(@Nullable String value) {
        return autoOrNull(value, ResolvableIntArray::parseArray, ResolvableIntArray::new);
    }

    @Override
    protected int @Nullable [] parse(@NotNull String value) {
        try {
            return parseArray(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Writes the ints comma separated ({@code 1,2,3}), the form {@link #auto(String)} reads.
     */
    @Override
    protected @NotNull Object serializeValue(int @NotNull [] value) {
        StringJoiner joiner = new StringJoiner(",");
        for (int i : value) {
            joiner.add(String.valueOf(i));
        }
        return joiner.toString();
    }

    private static int @Nullable [] parseArray(@NotNull String value) {
        String[] parts = value.split(",");
        int[] arr = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            arr[i] = Integer.parseInt(parts[i].trim());
        }
        return arr;
    }
}
