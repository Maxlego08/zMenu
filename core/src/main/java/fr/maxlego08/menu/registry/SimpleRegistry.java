package fr.maxlego08.menu.registry;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.RegistrationException;
import fr.maxlego08.menu.api.registry.RegistryListener;
import fr.maxlego08.menu.api.registry.RegistryType;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.UnaryOperator;

/**
 * A registry filled while plugins start, frozen for a static type. Reads follow aliases.
 *
 * <p>Registering is meant for the main thread. After {@link #freeze()}, the entries never change,
 * so any thread may read them.</p>
 *
 * <p>Each replaced entry is kept under its key, with its owner, and comes back when the owner of
 * its replacement is removed with {@link #unregisterAll(String)}.</p>
 *
 * @param <T> the type of the entries
 */
public final class SimpleRegistry<T extends Keyed> implements KeyedRegistry<T>, WritableRegistry<T> {

    private final RegistryType<T> type;
    private final Map<Key, T> entries = new LinkedHashMap<>();
    private final Map<Key, String> owners = new HashMap<>();
    private final Map<Key, Key> aliases = new LinkedHashMap<>();
    private final Map<Key, String> aliasOwners = new HashMap<>();
    private final Map<Key, Deque<Layer<T>>> replaced = new HashMap<>();
    private final List<RegistryListener<T>> listeners = new CopyOnWriteArrayList<>();
    private volatile List<T> valueList;
    private volatile boolean frozen;

    public SimpleRegistry(@NotNull RegistryType<T> type) {
        this.type = type;
    }

    @Override
    public @NotNull RegistryType<T> type() {
        return this.type;
    }

    /**
     * Tells {@code listener} about every change from now on, once it is readable.
     *
     * @param listener the listener
     * @return removes the listener
     */
    public @NotNull Runnable addListener(@NotNull RegistryListener<T> listener) {
        this.listeners.add(listener);
        return () -> this.listeners.remove(listener);
    }

    /**
     * Removes the listeners whose class a class loader defined, those of a plugin that disables.
     *
     * @return how many were removed
     */
    public int removeListeners(@NotNull ClassLoader loader) {
        int before = this.listeners.size();
        this.listeners.removeIf(listener -> listener.getClass().getClassLoader() == loader);
        return before - this.listeners.size();
    }

    @Override
    public <V extends T> @NotNull V register(@NotNull String owner, @NotNull V value) {
        Key key = value.key();
        synchronized (this) {
            this.checkWritable(key);
            this.checkType(value);
            this.checkFree(key, owner);

            this.entries.put(key, value);
            this.owners.put(key, owner);
            this.valueList = null;
        }
        for (RegistryListener<T> listener : this.listeners) {
            listener.onRegister(key, value, owner);
        }
        return value;
    }

    @Override
    public @NotNull T replace(@NotNull String owner, @NotNull T value) {
        Key key = value.key();
        T previous;
        synchronized (this) {
            this.checkWritable(key);
            this.checkType(value);
            if (!this.entries.containsKey(key)) {
                throw new RegistrationException(key.asString() + " is not an entry of " + this.type + ", " + owner + " cannot replace it");
            }
            previous = this.swapEntry(key, value, owner);
        }
        for (RegistryListener<T> listener : this.listeners) {
            listener.onReplace(key, previous, value, owner);
        }
        return previous;
    }

    @Override
    public @NotNull T compose(@NotNull String owner, @NotNull Key key, @NotNull UnaryOperator<T> wrapper) {
        Key target;
        T previous;
        T value;
        synchronized (this) {
            this.checkWritable(key);
            target = this.entries.containsKey(key) ? key : this.aliases.get(key);
            if (target == null) {
                throw new RegistrationException(key.asString() + " is not in registry " + this.type + ", " + owner + " cannot wrap it");
            }
            T current = this.entries.get(target);
            value = wrapper.apply(current);
            if (value == null) {
                throw new RegistrationException(owner + " wrapped " + target.asString() + " in " + this.type + " into nothing");
            }
            if (!target.equals(value.key())) {
                throw new RegistrationException(owner + " wrapped " + target.asString() + " in " + this.type + " into an entry with another key, " + value.key().asString());
            }
            this.checkType(value);
            previous = this.swapEntry(target, value, owner);
        }
        for (RegistryListener<T> listener : this.listeners) {
            listener.onReplace(target, previous, value, owner);
        }
        return value;
    }

    private T swapEntry(Key key, T value, String owner) {
        T previous = this.entries.put(key, value);
        String previousOwner = this.owners.put(key, owner);
        this.replaced.computeIfAbsent(key, ignored -> new ArrayDeque<>()).push(new Layer<>(previous, previousOwner));
        this.valueList = null;
        return previous;
    }

    @Override
    public synchronized boolean isAliasOf(@NotNull Key alias, @NotNull Key key) {
        return key.equals(this.aliases.get(alias));
    }

    @Override
    public void alias(@NotNull String owner, @NotNull Key from, @NotNull Key to) {
        T value;
        synchronized (this) {
            this.checkWritable(from);
            this.checkFree(from, owner);
            value = this.entries.get(to);
            if (value == null) {
                throw new RegistrationException("Alias " + from.asString() + " points to " + to.asString() + ", which is not in registry " + this.type);
            }
            this.aliases.put(from, to);
            this.aliasOwners.put(from, owner);
        }
        for (RegistryListener<T> listener : this.listeners) {
            listener.onRegister(from, value, owner);
        }
    }

    @Override
    public boolean unregister(@NotNull Key key) {
        List<Runnable> events = new ArrayList<>();
        boolean removed;
        synchronized (this) {
            this.checkWritable(key);
            removed = this.remove(key, events);
        }
        events.forEach(Runnable::run);
        return removed;
    }

    private boolean remove(Key key, List<Runnable> events) {
        Key target = this.aliases.remove(key);
        if (target != null) {
            this.aliasOwners.remove(key);
            T value = this.entries.get(target);
            events.add(() -> this.listeners.forEach(listener -> listener.onUnregister(key, value)));
            return true;
        }
        T value = this.entries.remove(key);
        if (value == null) return false;
        this.owners.remove(key);
        this.replaced.remove(key);
        this.aliases.values().removeIf(key::equals);
        this.aliasOwners.keySet().retainAll(this.aliases.keySet());
        this.valueList = null;
        events.add(() -> this.listeners.forEach(listener -> listener.onUnregister(key, value)));
        return true;
    }

    /**
     * Removes the entries and aliases of an owner. An entry it replaced or wrapped gets back the
     * entry it replaced, and the entries it had that were replaced since are forgotten.
     */
    @Override
    public int unregisterAll(@NotNull String owner) {
        List<Runnable> events = new ArrayList<>();
        int removed = 0;
        synchronized (this) {
            if (this.frozen) {
                throw new RegistrationException("Registry " + this.type + " is frozen, the entries of " + owner + " cannot be removed");
            }
            for (Key alias : List.copyOf(this.aliasOwners.keySet())) {
                if (owner.equals(this.aliasOwners.get(alias)) && this.remove(alias, events)) removed++;
            }
            for (Key key : List.copyOf(this.owners.keySet())) {
                if (!owner.equals(this.owners.get(key))) continue;
                if (this.restore(key, owner, events) || this.remove(key, events)) removed++;
            }
            for (Deque<Layer<T>> layers : this.replaced.values()) {
                layers.removeIf(layer -> owner.equals(layer.owner()));
            }
            this.replaced.values().removeIf(Deque::isEmpty);
        }
        events.forEach(Runnable::run);
        return removed;
    }

    /**
     * Puts back the newest replaced entry of {@code key} not owned by {@code owner}.
     *
     * @return whether an entry was put back
     */
    private boolean restore(Key key, String owner, List<Runnable> events) {
        Deque<Layer<T>> layers = this.replaced.get(key);
        if (layers == null) return false;
        Layer<T> layer;
        do {
            layer = layers.poll();
        } while (layer != null && owner.equals(layer.owner()));
        if (layer == null) return false;

        T current = this.entries.put(key, layer.value());
        this.owners.put(key, layer.owner());
        this.valueList = null;
        Layer<T> restored = layer;
        events.add(() -> this.listeners.forEach(listener -> listener.onReplace(key, current, restored.value(), restored.owner())));
        return true;
    }

    /**
     * @return a registry that is not frozen and has no listeners, holding the same entries, owners,
     * aliases and replaced entries
     */
    public synchronized @NotNull SimpleRegistry<T> copy() {
        SimpleRegistry<T> copy = new SimpleRegistry<>(this.type);
        copy.entries.putAll(this.entries);
        copy.owners.putAll(this.owners);
        copy.aliases.putAll(this.aliases);
        copy.aliasOwners.putAll(this.aliasOwners);
        this.replaced.forEach((key, layers) -> copy.replaced.put(key, new ArrayDeque<>(layers)));
        return copy;
    }

    private void checkWritable(Key key) {
        if (this.frozen) {
            throw new RegistrationException("Registry " + this.type + " is frozen, " + key.asString() + " cannot be changed. Register from onEnable, before the server has finished loading");
        }
    }

    private void checkType(T value) {
        if (!this.type.valueType().isInstance(value)) {
            throw new RegistrationException(value.key().asString() + " is a " + value.getClass().getName() + ", but registry " + this.type + " holds " + this.type.valueType().getName());
        }
    }

    private void checkFree(Key key, String owner) {
        String existing = this.owners.containsKey(key) ? this.owners.get(key) : this.aliasOwners.get(key);
        if (existing != null) {
            throw new RegistrationException(key.asString() + " is already registered in " + this.type + " by " + existing + ", " + owner + " cannot register it again");
        }
    }

    /**
     * Stops accepting entries.
     */
    public synchronized void freeze() {
        this.frozen = true;
        this.valueList = List.copyOf(this.entries.values());
    }

    public boolean isFrozen() {
        return this.frozen;
    }

    @Override
    public synchronized @NotNull Optional<T> get(@NotNull Key id) {
        T value = this.entries.get(id);
        if (value == null) {
            Key target = this.aliases.get(id);
            value = target == null ? null : this.entries.get(target);
        }
        return Optional.ofNullable(value);
    }

    @Override
    public synchronized boolean contains(@NotNull Key id) {
        return this.entries.containsKey(id) || this.aliases.containsKey(id);
    }

    @Override
    public synchronized boolean containsValue(@NotNull T value) {
        return this.entries.get(value.key()) == value;
    }

    @Override
    public synchronized @NotNull Optional<String> owner(@NotNull Key id) {
        String owner = this.owners.get(id);
        return Optional.ofNullable(owner != null ? owner : this.aliasOwners.get(id));
    }

    @Override
    public synchronized @NotNull Map<Key, Key> aliases() {
        return Map.copyOf(this.aliases);
    }

    @Override
    public synchronized @NotNull Set<Key> keys() {
        return Set.copyOf(this.entries.keySet());
    }

    @Override
    public @NotNull List<T> values() {
        List<T> list = this.valueList;
        if (list != null) return list;
        synchronized (this) {
            return this.valueList = List.copyOf(this.entries.values());
        }
    }

    private record Layer<T>(T value, String owner) {
    }
}
