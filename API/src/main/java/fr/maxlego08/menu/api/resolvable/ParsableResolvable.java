package fr.maxlego08.menu.api.resolvable;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * A resolvable that holds either a value parsed at load time, or a placeholder expression rendered for each build and
 * then parsed with {@link #parse}.
 *
 * @param <T> the type of the resolved value
 */
public abstract class ParsableResolvable<T> implements Resolvable<T> {
    private final @Nullable T resolvedValue;
    private final @Nullable String expression;
    /**
     * The expression compiled as text, on first use (a subclass that resolves it otherwise never compiles it): its
     * placeholders, zMenu's and PlaceholderAPI's, read from the build's values for its player.
     */
    private transient volatile @Nullable TextTemplate expressionTemplate;

    /**
     * Creates a resolvable from a value or an expression; exactly one of them must be non-null.
     *
     * @param resolvedValue the value, or null for an expression
     * @param expression    the placeholder expression, or null for a value
     * @throws IllegalArgumentException when both or neither are null
     */
    protected ParsableResolvable(@Nullable T resolvedValue, @Nullable String expression) {
        if ((resolvedValue == null) == (expression == null)) {
            throw new IllegalArgumentException(
                    "Exactly one of resolvedValue or expression must be non-null"
            );
        }

        this.resolvedValue = resolvedValue;
        this.expression = expression;
    }

    /**
     * Returns the held value, or renders the expression with the build's placeholders and parses the result.
     *
     * @param context the build context
     * @return the value, or null when the rendered expression does not parse
     */
    @Override
    public @Nullable T resolve(@NotNull BuildContext context) {

        if (this.getResolvedValue() != null) {
            return this.getResolvedValue();
        }

        String expression = this.getExpression();
        if (expression == null) {
            return null;
        }

        return this.parse(this.expressionTemplate(expression).render(context.getPlaceholders().values(), context.getPlayer()));
    }

    private @NotNull TextTemplate expressionTemplate(@NotNull String expression) {
        TextTemplate template = this.expressionTemplate;
        if (template == null) {
            template = TextService.get().flow().compileText(expression);
            this.expressionTemplate = template;
        }
        return template;
    }

    /**
     * Static when it holds a value, or an expression without placeholders.
     */
    @Override
    public boolean isStatic() {
        String expression = this.expression;
        return expression == null || this.expressionTemplate(expression).isStatic();
    }

    /**
     * Whether this resolvable holds an expression rather than a value.
     *
     * @return true when it holds an expression
     */
    public boolean isDynamic() {
        return this.expression != null;
    }

    /**
     * Returns the value parsed at load time.
     *
     * @return the value, or null when this resolvable holds an expression
     */
    public @Nullable T getResolvedValue() {
        return this.resolvedValue;
    }

    /**
     * Returns the placeholder expression as configured.
     *
     * @return the expression, or null when this resolvable holds a value
     */
    public @Nullable String getExpression() {
        return this.expression;
    }

    /**
     * Parses the rendered expression.
     *
     * @param value the expression with its placeholders replaced
     * @return the parsed value, or null when it is not valid
     */
    protected abstract @Nullable T parse(@NotNull String value);

    /**
     * Writes the placeholder expression as written, or the resolved value through {@link #serializeValue}.
     */
    @Override
    public @Nullable Object serialize() {
        if (this.expression != null) return this.expression;
        return this.serializeValue(Objects.requireNonNull(this.resolvedValue));
    }

    /**
     * Writes a resolved value the way {@link #parse} reads it back. Numbers, booleans and strings
     * are written as they are, enums by name, registry entries and keys by their key; other types
     * must override this.
     *
     * @param value The resolved value.
     * @return A plain value, a list or a map, ready to be written in YAML.
     * @throws UnsupportedOperationException If the value has no configuration form.
     */
    protected @Nullable Object serializeValue(@NotNull T value) {
        if (value instanceof Number || value instanceof Boolean || value instanceof String) return value;
        return switch (value) {
            case Enum<?> enumValue -> enumValue.name();
            case NamespacedKey key -> key.toString();
            case Keyed keyed -> keyed.getKey().toString();
            default -> throw new UnsupportedOperationException(this.getClass().getName() + " cannot serialize the value " + value);
        };
    }

    /**
     * Builds a resolvable from a configured string: an expression when it contains placeholders or fails to parse, a
     * value otherwise.
     *
     * @param value   the configured string
     * @param parser  parses the string, may throw
     * @param factory creates the resolvable from (value, expression), one of them null
     * @param <T>     the type of the value
     * @param <R>     the type of the resolvable
     * @return the resolvable
     */
    protected static <T, R extends ParsableResolvable<T>> @NotNull R auto(
            @NotNull String value,
            @NotNull Function<String, T> parser,
            @NotNull BiFunction<T, String, R> factory
    ) {
        if (Resolvable.isExpression(value)) {
            return factory.apply(null, value);
        }
        try {
            T parsed = parser.apply(value);
            return factory.apply(parsed, null);
        } catch (Exception e) {
            return factory.apply(null, value);
        }
    }

    /**
     * Like {@link #auto(String, Function, BiFunction)}, but holds the default value when the string is null.
     *
     * @param value        the configured string, may be null
     * @param defaultValue the value used when the string is null
     * @param parser       parses the string, may throw
     * @param factory      creates the resolvable from (value, expression), one of them null
     * @param <T>          the type of the value
     * @param <R>          the type of the resolvable
     * @return the resolvable
     */
    protected static <T, R extends ParsableResolvable<T>> @NotNull R auto(
            @Nullable String value,
            @NotNull T defaultValue,
            @NotNull Function<String, T> parser,
            @NotNull BiFunction<T, String, R> factory
    ) {
        if (value == null) {
            return factory.apply(defaultValue, null);
        }
        return auto(value, parser, factory);
    }

    /**
     * Like {@link #auto(String, Function, BiFunction)}, but returns null when the string is null.
     *
     * @param value   the configured string, may be null
     * @param parser  parses the string, may throw
     * @param factory creates the resolvable from (value, expression), one of them null
     * @param <T>     the type of the value
     * @param <R>     the type of the resolvable
     * @return the resolvable, or null
     */
    protected static <T, R extends ParsableResolvable<T>> @Nullable R autoOrNull(
            @Nullable String value,
            @NotNull Function<String, T> parser,
            @NotNull BiFunction<T, String, R> factory
    ) {
        if (value == null) return null;
        return auto(value, parser, factory);
    }
}
