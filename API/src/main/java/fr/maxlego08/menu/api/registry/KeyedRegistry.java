package fr.maxlego08.menu.api.registry;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.stream.Stream;

/**
 * A read-only view of a registry: values of type {@code T} indexed by their {@link Key}, with optional aliases.
 * Iterating it goes over {@link #values()}.
 *
 * @param <T> the type of the values
 */
@ApiStatus.NonExtendable
public interface KeyedRegistry<T extends Keyed> extends Iterable<T> {

    /**
     * Returns the type of this registry.
     *
     * @return the type of this registry
     */
    @NotNull RegistryType<T> type();

    /**
     * Finds an entry by its key or by one of its aliases.
     *
     * @param id the key or alias of the entry
     * @return the entry, or empty if neither a key nor an alias matches
     */
    @NotNull Optional<T> get(@NotNull Key id);

    /**
     * Returns an entry by its key or by one of its aliases.
     *
     * @param id the key or alias of the entry
     * @return the entry
     * @throws NoSuchElementException if neither a key nor an alias matches
     */
    default @NotNull T getOrThrow(@NotNull Key id) {
        return this.get(id).orElseThrow(() -> new NoSuchElementException("No entry " + id.asString() + " in registry " + this.type()));
    }

    /**
     * Tells whether a key or an alias is registered.
     *
     * @param id the key or alias
     * @return whether an entry or an alias has this key
     */
    boolean contains(@NotNull Key id);

    /**
     * Tells whether this exact instance is the entry registered under its own key.
     *
     * @param value the value
     * @return whether {@code value} is the registered entry of {@code value.key()}
     */
    boolean containsValue(@NotNull T value);

    /**
     * Returns the owner of an entry or an alias.
     *
     * @param id the key or alias
     * @return the name of what registered {@code id}, if it exists
     */
    @NotNull Optional<String> owner(@NotNull Key id);

    /**
     * Returns the aliases of this registry.
     *
     * @return the other names of entries, from the alias to the entry it points to
     */
    default @NotNull Map<Key, Key> aliases() {
        return Map.of();
    }

    /**
     * Returns the keys of the entries, aliases excluded.
     *
     * @return an immutable copy of the keys
     */
    @NotNull Set<Key> keys();

    /**
     * Returns the entries.
     *
     * @return an immutable list of the entries
     */
    @NotNull List<T> values();

    /**
     * Streams the entries.
     *
     * @return a stream of {@link #values()}
     */
    default @NotNull Stream<T> stream() {
        return this.values().stream();
    }

    /**
     * Returns the number of entries, aliases excluded.
     *
     * @return the number of entries
     */
    default int size() {
        return this.values().size();
    }

    @Override
    default @NotNull Iterator<T> iterator() {
        return this.values().iterator();
    }
}
