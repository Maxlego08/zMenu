package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.function.Function;

/**
 * The built-in {@link SettingType}s.
 */
public final class SettingTypes {

    /**
     * {@code true} or {@code false}; text also accepts {@code yes}/{@code no} and {@code on}/{@code off}.
     */
    public static final SettingType<Boolean> BOOLEAN = new BooleanType();

    /**
     * A whole number that fits in an {@code int}. Read exactly: {@code 1.5} or a too large number is refused.
     */
    public static final SettingType<Integer> INTEGER = new NumberType<>("integer", BigDecimal::intValueExact, SettingMessages.WHOLE_NUMBER);

    /**
     * A whole number that fits in a {@code long}, read without going through {@code float} or {@code double}.
     */
    public static final SettingType<Long> LONG = new NumberType<>("long", BigDecimal::longValueExact, SettingMessages.WHOLE_NUMBER);

    /**
     * A decimal number, finite.
     */
    public static final SettingType<Double> DOUBLE = new NumberType<>("decimal", BigDecimal::doubleValue, SettingMessages.NUMBER);

    /**
     * Any text; YAML numbers and booleans are read as their text.
     */
    public static final SettingType<String> STRING = new StringType();

    private SettingTypes() {
    }

    /**
     * Returns a type of enum constants.
     *
     * @param type the enum
     * @param <E>  the enum type
     * @return a type reading the constants of the enum by name, without case, {@code -} and space read as {@code _}
     */
    @NotNull
    public static <E extends Enum<E>> EnumSettingType<E> enumeration(@NotNull Class<E> type) {
        return new EnumSettingType<>(type);
    }

    /**
     * Returns a type of lists.
     *
     * @param elementType the type of each element
     * @param <E>         the element type
     * @return a type of immutable lists, written as YAML lists and typed one element per line
     */
    @NotNull
    public static <E> ListSettingType<E> list(@NotNull SettingType<E> elementType) {
        return new ListSettingType<>(elementType);
    }

    /**
     * Returns a type of durations.
     *
     * @param unit the unit of a bare number, in the file and in text ({@link ChronoUnit#MILLIS} to {@link ChronoUnit#DAYS})
     * @return a type of {@link java.time.Duration}s, typed as {@code 500ms}, {@code 10s}, {@code 1m30s}
     */
    @NotNull
    public static DurationSettingType duration(@NotNull ChronoUnit unit) {
        return new DurationSettingType(unit);
    }

    private static final class BooleanType implements SettingType<Boolean> {

        @Override
        public @NotNull String id() {
            return "boolean";
        }

        @Override
        public @NotNull SettingResult<Boolean> read(@NotNull Object raw) {
            if (raw instanceof Boolean value) {
                return SettingResult.ok(value);
            }
            return raw instanceof String text ? this.parse(text) : SettingResult.error(SettingMessages.message(SettingMessages.TRUE_OR_FALSE));
        }

        @Override
        public @NotNull Object write(@NotNull Boolean value) {
            return value;
        }

        @Override
        public @NotNull SettingResult<Boolean> parse(@NotNull String text) {
            return switch (text.trim().toLowerCase(Locale.ROOT)) {
                case "true", "yes", "on" -> SettingResult.ok(true);
                case "false", "no", "off" -> SettingResult.ok(false);
                default -> SettingResult.error(SettingMessages.message(SettingMessages.TRUE_OR_FALSE));
            };
        }

        @Override
        public @NotNull String format(@NotNull Boolean value) {
            return value.toString();
        }
    }

    private static final class NumberType<N extends Number> implements SettingType<N> {

        private final String id;
        private final Function<BigDecimal, N> converter;
        private final String expected;

        private NumberType(String id, Function<BigDecimal, N> converter, String expected) {
            this.id = id;
            this.converter = converter;
            this.expected = expected;
        }

        @Override
        public @NotNull String id() {
            return this.id;
        }

        @Override
        public @NotNull SettingResult<N> read(@NotNull Object raw) {
            if (raw instanceof Number || raw instanceof String) {
                return this.parse(raw.toString());
            }
            return SettingResult.error(SettingMessages.message(this.expected));
        }

        @Override
        public @NotNull Object write(@NotNull N value) {
            return value;
        }

        @Override
        public @NotNull SettingResult<N> parse(@NotNull String text) {
            BigDecimal decimal;
            try {
                decimal = new BigDecimal(text.trim());
            } catch (NumberFormatException exception) {
                return SettingResult.error(SettingMessages.message(this.expected));
            }
            try {
                N value = this.converter.apply(decimal);
                if (value instanceof Double number && number.isInfinite()) {
                    return SettingResult.error(SettingMessages.message(SettingMessages.TOO_LARGE));
                }
                return SettingResult.ok(value);
            } catch (ArithmeticException exception) {
                return SettingResult.error(SettingMessages.message(decimal.stripTrailingZeros().scale() > 0 ? this.expected : SettingMessages.TOO_LARGE));
            }
        }

        @Override
        public @NotNull String format(@NotNull N value) {
            if (value instanceof Double number) {
                return BigDecimal.valueOf(number).stripTrailingZeros().toPlainString();
            }
            return value.toString();
        }
    }

    private static final class StringType implements SettingType<String> {

        @Override
        public @NotNull String id() {
            return "string";
        }

        @Override
        public @NotNull SettingResult<String> read(@NotNull Object raw) {
            if (raw instanceof String || raw instanceof Number || raw instanceof Boolean || raw instanceof Character) {
                return SettingResult.ok(raw.toString());
            }
            return SettingResult.error(SettingMessages.message(SettingMessages.TEXT));
        }

        @Override
        public @NotNull Object write(@NotNull String value) {
            return value;
        }

        @Override
        public @NotNull SettingResult<String> parse(@NotNull String text) {
            return SettingResult.ok(text);
        }

        @Override
        public @NotNull String format(@NotNull String value) {
            return value;
        }
    }
}
