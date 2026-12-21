package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Function;

/**
 * The outcome of reading, parsing or validating a value: a value, problems, or both.
 * <p>
 * A value with problems is kept on purpose: an out-of-range number read from a file stays as written and is reported,
 * instead of being clamped or replaced. {@link #isSuccess()} is true only for a value without problems.
 *
 * @param <T> the type of the value
 */
public final class SettingResult<T> {

    private final T value;
    private final List<SettingMessage> problems;

    private SettingResult(@Nullable T value, @NotNull List<SettingMessage> problems) {
        this.value = value;
        this.problems = List.copyOf(problems);
    }

    /**
     * Creates a successful result.
     *
     * @param value the value
     * @param <T>   the type of the value
     * @return a result with this value and no problem
     */
    @NotNull
    public static <T> SettingResult<T> ok(@NotNull T value) {
        return new SettingResult<>(Objects.requireNonNull(value, "value"), List.of());
    }

    /**
     * Creates a failed result.
     *
     * @param problem why there is no value
     * @param <T>     the type of the value
     * @return a result without value
     */
    @NotNull
    public static <T> SettingResult<T> error(@NotNull SettingMessage problem) {
        return new SettingResult<>(null, List.of(problem));
    }

    /**
     * Creates a result holding a value and its problems.
     *
     * @param value    the value kept despite the problems
     * @param problems the problems, may be empty
     * @param <T>      the type of the value
     * @return a result with this value and these problems
     */
    @NotNull
    public static <T> SettingResult<T> partial(@NotNull T value, @NotNull List<SettingMessage> problems) {
        return new SettingResult<>(Objects.requireNonNull(value, "value"), problems);
    }

    /**
     * Returns whether there is a value.
     *
     * @return whether there is a value, with or without problems
     */
    @Contract(pure = true)
    public boolean hasValue() {
        return this.value != null;
    }

    /**
     * Returns whether the result is a success.
     *
     * @return whether there is a value and no problem
     */
    @Contract(pure = true)
    public boolean isSuccess() {
        return this.value != null && this.problems.isEmpty();
    }

    /**
     * Returns the value, problems or not.
     *
     * @return the value
     * @throws NoSuchElementException when there is none
     */
    @NotNull
    public T value() {
        if (this.value == null) {
            throw new NoSuchElementException("No value: " + this.problems);
        }
        return this.value;
    }

    /**
     * Returns the value, or a fallback when there is none.
     *
     * @param fallback the value to return when there is none
     * @return the value, or the fallback
     */
    @NotNull
    public T orElse(@NotNull T fallback) {
        return this.value == null ? fallback : this.value;
    }

    /**
     * Returns the problems.
     *
     * @return the problems, in the order they were found
     */
    @NotNull
    public List<SettingMessage> problems() {
        return this.problems;
    }

    /**
     * Formats the problems in English.
     *
     * @return the problems in English
     */
    @NotNull
    public List<String> problemTexts() {
        return this.problems.stream().map(SettingMessage::format).toList();
    }

    /**
     * Maps the value, keeping the problems.
     *
     * @param mapper turns the value into another one
     * @param <R>    the type of the mapped value
     * @return the mapped value with the same problems, or this result without value
     */
    @NotNull
    public <R> SettingResult<R> map(@NotNull Function<? super T, ? extends R> mapper) {
        if (this.value == null) {
            return new SettingResult<>(null, this.problems);
        }
        return new SettingResult<>(Objects.requireNonNull(mapper.apply(this.value)), this.problems);
    }

    /**
     * Adds problems to this result.
     *
     * @param problems more problems about the same value
     * @return this result with the problems added
     */
    @NotNull
    public SettingResult<T> withProblems(@NotNull List<SettingMessage> problems) {
        if (problems.isEmpty()) {
            return this;
        }
        List<SettingMessage> all = new ArrayList<>(this.problems);
        all.addAll(problems);
        return new SettingResult<>(this.value, all);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SettingResult<?> result && Objects.equals(this.value, result.value) && this.problems.equals(result.problems);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.value, this.problems);
    }

    @Override
    public String toString() {
        return "SettingResult{value=" + this.value + ", problems=" + this.problems + "}";
    }
}
