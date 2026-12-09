package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Common {@link SettingValidator}s.
 */
public final class SettingValidators {

    private SettingValidators() {
    }

    /**
     * Bounds a value, the bounds written with {@link String#valueOf}.
     *
     * @param min the smallest valid value, or null for none
     * @param max the largest valid value, or null for none
     * @param <T> the type of the value
     * @return a validator refusing values outside {@code min..max}
     */
    @NotNull
    public static <T extends Comparable<? super T>> SettingValidator<T> range(@Nullable T min, @Nullable T max) {
        return range(min, max, String::valueOf);
    }

    /**
     * Bounds a value.
     *
     * @param min       the smallest valid value, or null for none
     * @param max       the largest valid value, or null for none
     * @param formatter writes the bounds in the problem
     * @param <T>       the type of the value
     * @return a validator refusing values outside {@code min..max}
     * @throws IllegalArgumentException if {@code min} is greater than {@code max}
     */
    @NotNull
    public static <T extends Comparable<? super T>> SettingValidator<T> range(@Nullable T min, @Nullable T max, @NotNull Function<? super T, String> formatter) {
        if (min != null && max != null && min.compareTo(max) > 0) {
            throw new IllegalArgumentException("min " + min + " is greater than max " + max);
        }
        return value -> {
            boolean tooSmall = min != null && value.compareTo(min) < 0;
            boolean tooLarge = max != null && value.compareTo(max) > 0;
            if (!tooSmall && !tooLarge) {
                return null;
            }
            if (min != null && max != null) {
                return SettingMessages.message(SettingMessages.BETWEEN, "min", formatter.apply(min), "max", formatter.apply(max));
            }
            return tooSmall ? SettingMessages.message(SettingMessages.AT_LEAST, "min", formatter.apply(min))
                    : SettingMessages.message(SettingMessages.AT_MOST, "max", formatter.apply(max));
        };
    }

    /**
     * Bounds the length of a text.
     *
     * @param maxLength the largest valid number of characters
     * @return a validator refusing longer texts
     */
    @NotNull
    public static SettingValidator<String> maxLength(int maxLength) {
        if (maxLength < 0) {
            throw new IllegalArgumentException("maxLength must not be negative");
        }
        return value -> value.length() > maxLength ? SettingMessages.message(SettingMessages.MAX_LENGTH, "max", maxLength) : null;
    }

    /**
     * Refuses blank texts.
     *
     * @return a validator refusing empty and blank texts
     */
    @NotNull
    public static SettingValidator<String> notBlank() {
        return value -> value.isBlank() ? SettingMessages.message(SettingMessages.NOT_EMPTY) : null;
    }

    /**
     * Requires a text to match a pattern.
     *
     * @param regex       the pattern the whole text must match
     * @param description what the pattern means, for the problem ("a host name")
     * @return a validator refusing texts that do not match
     */
    @NotNull
    public static SettingValidator<String> matches(@NotNull String regex, @NotNull String description) {
        Pattern pattern = Pattern.compile(regex);
        return value -> pattern.matcher(value).matches() ? null : SettingMessages.message(SettingMessages.PATTERN, "description", description);
    }

    /**
     * Bounds the size of a collection.
     *
     * @param min the smallest valid number of elements
     * @param max the largest valid number of elements, or {@link Integer#MAX_VALUE}
     * @param <C> the type of the collection
     * @return a validator refusing collections of another size
     * @throws IllegalArgumentException if {@code min} is negative or greater than {@code max}
     */
    @NotNull
    public static <C extends Collection<?>> SettingValidator<C> size(int min, int max) {
        if (min < 0 || max < min) {
            throw new IllegalArgumentException("invalid size range " + min + ".." + max);
        }
        return value -> {
            if (value.size() >= min && value.size() <= max) {
                return null;
            }
            if (max == Integer.MAX_VALUE) {
                return SettingMessages.message(SettingMessages.ENTRIES_AT_LEAST, "min", min);
            }
            return min == 0 ? SettingMessages.message(SettingMessages.ENTRIES_AT_MOST, "max", max)
                    : SettingMessages.message(SettingMessages.ENTRIES_BETWEEN, "min", min, "max", max);
        };
    }

    /**
     * Validates every element of a list.
     *
     * @param validator the validator of one element
     * @param <E>       the type of the elements
     * @return a validator of lists checking every element, the problem naming the first invalid one
     */
    @NotNull
    public static <E> SettingValidator<List<E>> each(@NotNull SettingValidator<? super E> validator) {
        return value -> {
            for (int index = 0; index < value.size(); index++) {
                SettingMessage problem = validator.check(value.get(index));
                if (problem != null) {
                    return SettingMessages.message(SettingMessages.ENTRY, "index", index + 1, "value", value.get(index), "problem", problem);
                }
            }
            return null;
        };
    }

    /**
     * Restricts a value to a set of values.
     *
     * @param allowed the valid values
     * @param <T>     the type of the value
     * @return a validator refusing any other value
     */
    @NotNull
    public static <T> SettingValidator<T> oneOf(@NotNull Collection<? extends T> allowed) {
        Set<T> copy = Set.copyOf(allowed);
        return value -> copy.contains(value) ? null : SettingMessages.message(SettingMessages.ONE_OF, "values", copy);
    }

    /**
     * Combines validators.
     *
     * @param validators validators to run in order
     * @param <T>        the type of the value
     * @return a validator returning the first problem found
     */
    @SafeVarargs
    @NotNull
    public static <T> SettingValidator<T> all(@NotNull SettingValidator<? super T>... validators) {
        List<SettingValidator<? super T>> list = List.of(validators);
        return value -> list.stream().map(validator -> validator.check(value)).filter(Objects::nonNull).findFirst().orElse(null);
    }
}
