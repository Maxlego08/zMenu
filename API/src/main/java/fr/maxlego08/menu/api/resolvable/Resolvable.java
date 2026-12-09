package fr.maxlego08.menu.api.resolvable;

import com.google.common.base.Preconditions;
import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.StaticCheck;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A configured value that may hold placeholders, resolved for a player each time an item or menu element is built.
 *
 * @param <T> the type of the resolved value
 */
public interface Resolvable<T> {

    /**
     * Resolves this value for the build's player and placeholders.
     *
     * @param context the build context
     * @return the resolved value, or null when it cannot be resolved (for example an expression that does not parse)
     */
    @Nullable T resolve(@NotNull BuildContext context);

    /**
     * Whether this value is the same for every player and every build: no placeholder in it, nor in its parts. A built
     * item made only of static values can be kept and given again. zMenu's resolvables answer from their fields
     * ({@link StaticCheck}); a resolvable of another plugin is dynamic unless it overrides this.
     *
     * @return true when the value never changes
     */
    default boolean isStatic() {
        return StaticCheck.fieldsStatic(this);
    }

    /**
     * Returns this value in the form the configuration holds it, so a component loader reading it
     * back builds the same resolvable: the placeholder expression as written, or the value itself.
     *
     * @return A plain value, a list or a map, ready to be written in YAML.
     * @throws UnsupportedOperationException If this resolvable cannot be written back.
     */
    default @Nullable Object serialize() {
        throw new UnsupportedOperationException(this.getClass().getName() + " cannot be serialized");
    }

    /**
     * Serializes a list of resolvables, in order; a null entry stays null.
     *
     * @param resolvables the resolvables to serialize
     * @return the serialized values, see {@link #serialize()}
     */
    static @NotNull List<Object> serializeList(@NotNull List<? extends @Nullable Resolvable<?>> resolvables) {
        List<Object> values = new ArrayList<>(resolvables.size());
        for (Resolvable<?> resolvable : resolvables) {
            values.add(resolvable == null ? null : resolvable.serialize());
        }
        return values;
    }

    /**
     * Whether a configured string is a placeholder expression: it contains at least two {@code %}.
     *
     * @param toResolve the configured string
     * @return true when the string must be resolved for each player
     */
    static boolean isExpression(@NotNull String toResolve) {
        int first = toResolve.indexOf('%');
        return first != -1 && toResolve.indexOf('%', first + 1) != -1;
    }

    /**
     * Resolves a value and gives it to the consumer; does nothing when the resolvable is null or resolves to null.
     *
     * @param context    the build context
     * @param resolvable the resolvable, may be null
     * @param consumer   receives the resolved value
     * @param <X>        the type of the value
     */
    static <X> void applyResolvable(@NotNull BuildContext context, @Nullable Resolvable<X> resolvable, @NotNull Consumer<X> consumer) {
        if (resolvable == null) {
            return;
        }

        X value = resolvable.resolve(context);
        if (value != null) {
            consumer.accept(value);
        }
    }

    /**
     * Resolves a list of values into an {@link ArrayList} and gives it to the consumer. Null entries and null results are
     * skipped; nothing is given when the list is null or no value resolves.
     *
     * @param context     the build context
     * @param resolvables the resolvables, may be null
     * @param consumer    receives the resolved values
     * @param <X>         the type of the values
     */
    static <X> void applyResolvable(
            @NotNull BuildContext context,
            @Nullable List<? extends @Nullable Resolvable<X>> resolvables,
            @NotNull Consumer<List<X>> consumer) {
        applyResolvable(context, resolvables, ArrayList::new, consumer);
    }

    /**
     * Resolves a list of values into a collection made by the factory and gives it to the consumer. Null entries and null
     * results are skipped; nothing is given when the list is null or no value resolves.
     *
     * @param context           the build context
     * @param resolvables       the resolvables, may be null
     * @param collectionFactory creates the collection to fill
     * @param consumer          receives the resolved values
     * @param <X>               the type of the values
     * @param <C>               the type of the collection
     */
    static <X, C extends Collection<X>> void applyResolvable(
            @NotNull BuildContext context,
            @Nullable List<? extends @Nullable Resolvable<X>> resolvables,
            @NotNull Supplier<C> collectionFactory,
            @NotNull Consumer<C> consumer) {
        if (resolvables == null) return;

        C values = collectionFactory.get();
        for (Resolvable<X> resolvable : resolvables) {
            if (resolvable != null) {
                X value = resolvable.resolve(context);
                if (value != null) {
                    values.add(value);
                }
            }
        }
        if (!values.isEmpty()) {
            consumer.accept(values);
        }
    }

    /**
     * Resolves the values of a map and gives the result to the consumer, see {@link #resolveMap}. Nothing is given when
     * the map is null or no value resolves.
     *
     * @param context     the build context
     * @param resolvables the resolvables by key, may be null
     * @param consumer    receives the resolved values by key
     * @param <K>         the type of the keys
     * @param <V>         the type of the values
     */
    static <K, V> void applyResolvable(
            @NotNull BuildContext context,
            @Nullable Map<K, ? extends @Nullable Resolvable<V>> resolvables,
            @NotNull Consumer<Map<K, V>> consumer
    ) {
        if (resolvables == null) {
            return;
        }

        Map<K, V> values = resolveMap(context, resolvables);

        if (!values.isEmpty()) {
            consumer.accept(values);
        }
    }

    /**
     * Resolves a value that may be absent.
     *
     * @param context    the build context
     * @param resolvable the resolvable, may be null
     * @param <X>        the type of the value
     * @return the resolved value, or null when the resolvable is null or resolves to null
     */
    static <X> @Nullable X resolve(@NotNull BuildContext context, @Nullable Resolvable<X> resolvable) {
        if (resolvable == null) {
            return null;
        }
        return resolvable.resolve(context);
    }

    /**
     * Resolves a value, falling back to a default.
     *
     * @param context      the build context
     * @param resolvable   the resolvable, may be null
     * @param defaultValue returned when the resolvable is null or resolves to null
     * @param <X>          the type of the value
     * @return the resolved value or the default
     */
    static <X> @NotNull X resolveOrDefault(
            @NotNull BuildContext context,
            @Nullable Resolvable<X> resolvable,
            @NotNull X defaultValue
    ) {
        Preconditions.checkNotNull(defaultValue, "Default value cannot be null");
        if (resolvable == null) {
            return defaultValue;
        }

        X value = resolvable.resolve(context);
        return value != null ? value : defaultValue;
    }

    /**
     * Resolves a list of values, in order, skipping null entries and null results.
     *
     * @param context     the build context
     * @param resolvables the resolvables, may be null
     * @param <X>         the type of the values
     * @return a new mutable list, empty when the list is null
     */
    static <X> @NotNull List<X> resolveList(
            @NotNull BuildContext context,
            @Nullable List<? extends @Nullable Resolvable<X>> resolvables
    ) {
        List<X> values = new ArrayList<>();

        if (resolvables == null) {
            return values;
        }

        for (Resolvable<X> resolvable : resolvables) {
            if (resolvable != null) {
                X value = resolvable.resolve(context);

                if (value != null) {
                    values.add(value);
                }
            }
        }

        return values;
    }

    /**
     * Resolves the values of a map, skipping null values and null results.
     *
     * @param context     the build context
     * @param resolvables the resolvables by key, may be null
     * @param <K>         the type of the keys
     * @param <V>         the type of the values
     * @return a new mutable {@link HashMap}, empty when the map is null
     */
    static <K, V> @NotNull Map<K, V> resolveMap(
            @NotNull BuildContext context,
            @Nullable Map<K, ? extends @Nullable Resolvable<V>> resolvables
    ) {
        Map<K, V> values = new HashMap<>();

        if (resolvables == null) {
            return values;
        }

        for (Map.Entry<K, ? extends Resolvable<V>> entry : resolvables.entrySet()) {
            Resolvable<V> resolvable = entry.getValue();

            if (resolvable != null) {
                V value = resolvable.resolve(context);

                if (value != null) {
                    values.put(entry.getKey(), value);
                }
            }
        }

        return values;
    }
}