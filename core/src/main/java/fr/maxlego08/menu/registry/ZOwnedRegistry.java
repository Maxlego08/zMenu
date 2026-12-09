package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.OwnedRegistry;
import fr.maxlego08.menu.api.registry.RegistryType;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * A registry written as one owner.
 */
final class ZOwnedRegistry<T extends Keyed> implements OwnedRegistry<T> {

    private final KeyedRegistry<T> read;
    private final WritableRegistry<T> write;
    private final String owner;

    ZOwnedRegistry(@NotNull KeyedRegistry<T> read, @NotNull WritableRegistry<T> write, @NotNull String owner) {
        this.read = read;
        this.write = write;
        this.owner = owner;
    }

    @Override
    public <V extends T> @NotNull V register(@NotNull V value, @NotNull Key... aliases) {
        return this.write.register(this.owner, value, List.of(aliases));
    }

    @Override
    public @NotNull T replace(@NotNull T value) {
        return this.write.replace(this.owner, value);
    }

    @Override
    public <V extends T> @NotNull V registerOrReplace(@NotNull V value) {
        return this.write.registerOrReplace(this.owner, value);
    }

    @Override
    public @NotNull T compose(@NotNull Key key, @NotNull UnaryOperator<T> wrapper) {
        return this.write.compose(this.owner, key, wrapper);
    }

    @Override
    public boolean unregister(@NotNull Key key) {
        return this.write.unregister(key);
    }

    @Override
    public @NotNull RegistryType<T> type() {
        return this.read.type();
    }

    @Override
    public @NotNull Optional<T> get(@NotNull Key id) {
        return this.read.get(id);
    }

    @Override
    public boolean contains(@NotNull Key id) {
        return this.read.contains(id);
    }

    @Override
    public boolean containsValue(@NotNull T value) {
        return this.read.containsValue(value);
    }

    @Override
    public @NotNull Optional<String> owner(@NotNull Key id) {
        return this.read.owner(id);
    }

    @Override
    public @NotNull Set<Key> keys() {
        return this.read.keys();
    }

    @Override
    public @NotNull List<T> values() {
        return this.read.values();
    }
}
