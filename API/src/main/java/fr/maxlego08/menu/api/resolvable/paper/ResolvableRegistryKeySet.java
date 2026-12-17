package fr.maxlego08.menu.api.resolvable.paper;

import fr.maxlego08.menu.api.resolvable.Resolvable;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import io.papermc.paper.registry.tag.Tag;
import org.bukkit.Keyed;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Builds resolvable key sets of a Paper registry, from lists of keys or from tags.
 */
public final class ResolvableRegistryKeySet {

    private ResolvableRegistryKeySet() {}

    /**
     * Reads a key set from a single key or a list of keys; null list entries are skipped, others are read with
     * {@code toString()}.
     *
     * @param registryKey the registry
     * @param value       a string or a list
     * @param <T>         the registry entry type
     * @return the resolvable
     * @throws IllegalArgumentException when the value is neither a string nor a list
     */
    @NotNull
    public static <T extends Keyed> TypedKeySetResolvable<T> typedKeySet(
            @NotNull RegistryKey<T> registryKey,
            @NotNull Object value
    ) {
        if (value instanceof String string) {
            return typedKeySet(registryKey, Collections.singletonList(string));
        }
        if (value instanceof List<?> list) {
            List<String> strings = new ArrayList<>(list.size());
            for (Object item : list) {
                if (item != null) strings.add(item.toString());
            }
            return typedKeySet(registryKey, strings);
        }
        throw new IllegalArgumentException("Expected String or List, got " + value.getClass());
    }

    /**
     * Reads a key set holding a single key.
     *
     * @param registryKey the registry
     * @param value       the key
     * @param <T>         the registry entry type
     * @return the resolvable
     */
    @NotNull
    public static <T extends Keyed> TypedKeySetResolvable<T> typedKeySet(
            @NotNull RegistryKey<T> registryKey,
            @NotNull String value
    ) {
        return typedKeySet(registryKey, Collections.singletonList(value));
    }

    /**
     * Reads a key set from a list of keys, each read with {@link ResolvableRegistryKey#typedKey}.
     *
     * @param registryKey the registry
     * @param values      the keys
     * @param <T>         the registry entry type
     * @return the resolvable
     */
    @NotNull
    public static <T extends Keyed> TypedKeySetResolvable<T> typedKeySet(
            @NotNull RegistryKey<T> registryKey,
            @NotNull List<String> values
    ) {
        List<Resolvable<TypedKey<T>>> keys = new ArrayList<>(values.size());
        for (String value : values) {
            keys.add(ResolvableRegistryKey.typedKey(registryKey, value));
        }
        return new TypedKeySetResolvable<>(registryKey, keys);
    }

    /**
     * Creates a resolvable holding a copy of a key set: a {@link TagKeySetResolvable} for a tag, a
     * {@link TypedKeySetResolvable} otherwise.
     *
     * @param set the key set
     * @param <T> the registry entry type
     * @return the resolvable, or null for an empty set
     */
    public static <T extends Keyed> @Nullable Resolvable<RegistryKeySet<T>> of(@NotNull RegistryKeySet<T> set) {
        if (set instanceof Tag<T> tag) {
            return new TagKeySetResolvable<>(set.registryKey(), ResolvableRegistryKey.tagKey(set.registryKey(), tag.tagKey().key().asString()));
        }
        if (set.values().isEmpty()) return null;
        List<String> keys = new ArrayList<>(set.values().size());
        for (TypedKey<T> key : set.values()) {
            keys.add(key.key().asString());
        }
        return typedKeySet(set.registryKey(), keys);
    }

    /**
     * Like {@link #typedKeySet(RegistryKey, Object)}, but returns null for a null value.
     *
     * @param registryKey the registry
     * @param value       a string or a list, may be null
     * @param <T>         the registry entry type
     * @return the resolvable, or null
     * @throws IllegalArgumentException when the value is neither null, a string nor a list
     */
    @Nullable
    @Contract("_, null -> null; _, !null -> !null")
    public static <T extends Keyed> TypedKeySetResolvable<T> typedKeySetOrNull(
            @NotNull RegistryKey<T> registryKey,
            @Nullable Object value
    ) {
        if (value == null) return null;
        return typedKeySet(registryKey, value);
    }

    /**
     * Like {@link #typedKeySet(RegistryKey, List)}, but returns null for a null or empty list.
     *
     * @param registryKey the registry
     * @param values      the keys, may be null
     * @param <T>         the registry entry type
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("_, null -> null; _, !null -> !null")
    public static <T extends Keyed> Resolvable<RegistryKeySet<T>> typedKeySetOrNull(
            @NotNull RegistryKey<T> registryKey,
            @Nullable List<String> values
    ) {
        if (values == null || values.isEmpty()) return null;
        return typedKeySet(registryKey, values);
    }
}
