package fr.maxlego08.menu.api.resolvable.lang;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.StringJoiner;

/**
 * A byte array written comma separated ({@code 1,2,3}), that may be given as a placeholder expression; a rendered
 * expression with a part that is not a byte resolves to null.
 */
public final class ResolvableByteArray extends ParsableResolvable<byte[]> {

    private ResolvableByteArray(@Nullable byte[] resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed array.
     *
     * @param value the array
     * @return the resolvable
     */
    public static @NotNull ResolvableByteArray of(@NotNull byte[] value) {
        return new ResolvableByteArray(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed as a comma separated array at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableByteArray of(@NotNull String expression) {
        return new ResolvableByteArray(null, expression);
    }

    /**
     * Reads a configured string: a fixed array when it parses, an expression otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableByteArray auto(@NotNull String value) {
        return auto(value, ResolvableByteArray::parseArray, ResolvableByteArray::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableByteArray autoOrNull(@Nullable String value) {
        return autoOrNull(value, ResolvableByteArray::parseArray, ResolvableByteArray::new);
    }

    @Override
    protected byte @Nullable [] parse(@NotNull String value) {
        try {
            return parseArray(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Writes the bytes comma separated ({@code 1,2,3}), the form {@link #auto(String)} reads.
     */
    @Override
    protected @NotNull Object serializeValue(byte @NotNull [] value) {
        StringJoiner joiner = new StringJoiner(",");
        for (byte b : value) {
            joiner.add(String.valueOf(b));
        }
        return joiner.toString();
    }

    private static byte @Nullable [] parseArray(@NotNull String value) {
        String[] parts = value.split(",");
        byte[] arr = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            arr[i] = Byte.parseByte(parts[i].trim());
        }
        return arr;
    }
}
