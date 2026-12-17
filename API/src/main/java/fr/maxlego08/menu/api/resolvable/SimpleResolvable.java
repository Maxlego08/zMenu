package fr.maxlego08.menu.api.resolvable;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/**
 * A {@link ParsableResolvable} parsed by a given function; a parse failure resolves to null.
 *
 * @param <T> the type of the resolved value
 */
public final class SimpleResolvable<T> extends ParsableResolvable<T> {
    private final Function<String, T> parser;

    private SimpleResolvable(@Nullable T resolvedValue, @Nullable String expression, @NotNull Function<String, T> parser) {
        super(resolvedValue, expression);
        this.parser = parser;
    }

    /**
     * Creates a resolvable holding a fixed value.
     *
     * @param value  the value
     * @param parser the parser, kept for consistency with expressions
     * @param <T>    the type of the value
     * @return the resolvable
     */
    public static <T> @NotNull SimpleResolvable<T> of(@NotNull T value, @NotNull Function<String, T> parser) {
        return new SimpleResolvable<>(value, null, parser);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed by the parser at each build.
     *
     * @param expression the placeholder expression
     * @param parser     parses the rendered expression, may throw
     * @param <T>        the type of the value
     * @return the resolvable
     */
    public static <T> @NotNull SimpleResolvable<T> ofExpression(@NotNull String expression, @NotNull Function<String, T> parser) {
        return new SimpleResolvable<>(null, expression, parser);
    }

    @Override
    protected @Nullable T parse(@NotNull String value) {
        try {
            return this.parser.apply(value);
        } catch (Exception exception) {
            return null;
        }
    }
}
