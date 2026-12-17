package fr.maxlego08.menu.api.variable;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * The value of a variable at one moment. Variables never change in place: a write produces a new
 * {@code Variable}.
 *
 * @param ref       which variable
 * @param text      the value as text; for a number, its plain form without trailing zeros
 * @param number    the value as a number, or null when it is not a number
 * @param expiresAt when it expires, in milliseconds since the epoch, or 0 when it never does
 */
@ApiStatus.Experimental
public record Variable(@NotNull VariableRef ref, @NotNull String text, @Nullable BigDecimal number, long expiresAt) {

    /**
     * Builds a variable from a text, kept as a number when it reads as one ({@code 10},
     * {@code -2.5}).
     *
     * @param ref       which variable
     * @param text      the value
     * @param expiresAt when it expires, in milliseconds since the epoch, or 0 when it never does
     * @return the variable
     */
    public static @NotNull Variable of(@NotNull VariableRef ref, @NotNull String text, long expiresAt) {
        BigDecimal number = parseNumber(text);
        return number == null ? new Variable(ref, text, null, expiresAt) : ofNumber(ref, number, expiresAt);
    }

    /**
     * Builds a variable holding a number, its text being the number's {@link #format(BigDecimal) plain form}.
     *
     * @param ref       which variable
     * @param number    the value
     * @param expiresAt when it expires, in milliseconds since the epoch, or 0 when it never does
     * @return the variable
     */
    public static @NotNull Variable ofNumber(@NotNull VariableRef ref, @NotNull BigDecimal number, long expiresAt) {
        return new Variable(ref, format(number), number, expiresAt);
    }

    /**
     * The most digits a number holds, before and after its decimal point: a text holding more is text.
     */
    public static final int MAX_NUMBER_DIGITS = 64;

    /**
     * Reads the number a text holds. Commas are read as decimal points. A number written with more than
     * {@value #MAX_NUMBER_DIGITS} digits before or after its decimal point ({@code 1e999999999}) is text, so that a
     * value a player typed can never make a number too large to write.
     *
     * @param text the text, may be null
     * @return the number a text holds, or null
     */
    public static @Nullable BigDecimal parseNumber(@Nullable String text) {
        if (text == null) return null;
        String trimmed = text.trim().replace(",", ".");
        if (trimmed.isEmpty()) return null;
        try {
            BigDecimal number = new BigDecimal(trimmed);
            long integerDigits = (long) number.precision() - number.scale();
            if (integerDigits > MAX_NUMBER_DIGITS || number.scale() > MAX_NUMBER_DIGITS) return null;
            return number;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    /**
     * Writes a number in its plain form.
     *
     * @param number the number
     * @return a number without trailing zeros or exponent: {@code 15}, {@code 2.5}
     */
    public static @NotNull String format(@NotNull BigDecimal number) {
        BigDecimal stripped = number.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0).toPlainString() : stripped.toPlainString();
    }

    /**
     * Returns the value as a number.
     *
     * @return the number, or empty when the value is not a number
     */
    public @NotNull Optional<BigDecimal> asNumber() {
        return Optional.ofNullable(this.number);
    }

    /**
     * Tells whether the variable has expired.
     *
     * @return true when it has an expiry date in the past
     */
    public boolean isExpired() {
        return this.expiresAt != 0 && System.currentTimeMillis() > this.expiresAt;
    }
}
