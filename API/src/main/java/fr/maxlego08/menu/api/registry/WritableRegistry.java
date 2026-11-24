package fr.maxlego08.menu.api.registry;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * The write side of a {@link KeyedRegistry}, used while plugins register their entries.
 *
 * <p>An {@link RegistryType.Kind#OPEN open} registry, like every registry of zMenu, accepts entries
 * at any time and forgets those of a plugin when it disables. A {@link RegistryType.Kind#STATIC static}
 * registry stops accepting changes once the server has finished loading.</p>
 *
 * <p>Any entry can be replaced or wrapped, zMenu's included, with {@link #replace(String, Keyed)} and
 * {@link #compose(String, Key, UnaryOperator)}. The entry that was replaced is kept: when the owner of
 * the replacement is removed with {@link #unregisterAll(String)} (which happens when its plugin
 * disables), the replaced entry comes back with its own owner.</p>
 *
 * @param <T> the type of the entries
 */
@ApiStatus.NonExtendable
public interface WritableRegistry<T extends Keyed> {

    @NotNull RegistryType<T> type();

    /**
     * Registers an entry under its own {@link Keyed#key() key}.
     *
     * @param owner the name of what registers it, shown when two entries clash
     * @param value the entry
     * @return the entry
     * @throws RegistrationException if the registry is frozen, the key is taken, or the value has the wrong type
     */
    <V extends T> @NotNull V register(@NotNull String owner, @NotNull V value);

    default <V extends T> @NotNull V register(@NotNull Plugin owner, @NotNull V value) {
        return this.register(owner.getName(), value);
    }

    /**
     * Registers an entry under its own key, and under each of its other names. A name equal to the
     * key, or given twice, is registered once. Either every name is registered, or none is.
     *
     * @param owner   the name of what registers it, shown when two entries clash
     * @param value   the entry
     * @param aliases the other names of the entry
     * @return the entry
     * @throws RegistrationException if the registry is frozen, a name is taken, or the value has the wrong type
     */
    default <V extends T> @NotNull V register(@NotNull String owner, @NotNull V value, @NotNull Collection<Key> aliases) {
        this.register(owner, value);
        try {
            aliases.stream().distinct().filter(alias -> !alias.equals(value.key())).forEach(alias -> this.alias(owner, alias, value.key()));
        } catch (RegistrationException exception) {
            this.unregister(value.key());
            throw exception;
        }
        return value;
    }

    default <V extends T> @NotNull V register(@NotNull Plugin owner, @NotNull V value, @NotNull Collection<Key> aliases) {
        return this.register(owner.getName(), value, aliases);
    }

    /**
     * Replaces the entry registered under the key of {@code value}. The aliases of that key now
     * point to {@code value}, and {@code owner} becomes the owner of the entry. The replaced entry is
     * kept and comes back when the entries of {@code owner} are removed.
     *
     * @param owner the name of what replaces it
     * @param value the new entry
     * @return the entry that was replaced
     * @throws RegistrationException if the registry is frozen, no entry has this key (an alias is not
     *                               an entry), or the value has the wrong type
     */
    @NotNull T replace(@NotNull String owner, @NotNull T value);

    default @NotNull T replace(@NotNull Plugin owner, @NotNull T value) {
        return this.replace(owner.getName(), value);
    }

    /**
     * Registers an entry, or {@link #replace(String, Keyed) replaces} the entry with the same key.
     *
     * @param owner the name of what registers it
     * @param value the entry
     * @return the entry
     * @throws RegistrationException if the registry is frozen, the key is an alias, or the value has the wrong type
     */
    default <V extends T> @NotNull V registerOrReplace(@NotNull String owner, @NotNull V value) {
        if (this.contains(value.key())) {
            this.replace(owner, value);
            return value;
        }
        return this.register(owner, value);
    }

    default <V extends T> @NotNull V registerOrReplace(@NotNull Plugin owner, @NotNull V value) {
        return this.registerOrReplace(owner.getName(), value);
    }

    /**
     * Registers an entry, or replaces the entry with the same key, then adds each of its other names
     * that does not exist yet. If a name is taken, the names added by this call are removed again,
     * but a replaced entry stays replaced.
     *
     * @param owner   the name of what registers it
     * @param value   the entry
     * @param aliases the other names of the entry
     * @return the entry
     * @throws RegistrationException if the registry is frozen, the key or a name is taken by something
     *                               else, or the value has the wrong type
     */
    default <V extends T> @NotNull V registerOrReplace(@NotNull String owner, @NotNull V value, @NotNull Collection<Key> aliases) {
        if (!this.contains(value.key())) return this.register(owner, value, aliases);
        this.replace(owner, value);
        List<Key> added = new ArrayList<>();
        try {
            for (Key alias : aliases.stream().distinct().filter(alias -> !alias.equals(value.key())).toList()) {
                if (this.isAliasOf(alias, value.key())) continue;
                this.alias(owner, alias, value.key());
                added.add(alias);
            }
        } catch (RegistrationException exception) {
            added.forEach(this::unregister);
            throw exception;
        }
        return value;
    }

    default <V extends T> @NotNull V registerOrReplace(@NotNull Plugin owner, @NotNull V value, @NotNull Collection<Key> aliases) {
        return this.registerOrReplace(owner.getName(), value, aliases);
    }

    /**
     * Wraps an entry: the entry becomes {@code wrapper.apply(current)}, for example a loader that
     * logs, then calls the loader it wraps. Works like {@link #replace(String, Keyed)}: the aliases
     * are kept, {@code owner} becomes the owner, and the wrapped entry comes back when the entries of
     * {@code owner} are removed.
     *
     * @param owner   the name of what wraps it
     * @param key     the key of the entry, or one of its aliases
     * @param wrapper builds the new entry from the current one
     * @return the new entry
     * @throws RegistrationException if the registry is frozen, no entry has this key, or the new entry
     *                               has another key or the wrong type
     */
    @NotNull T compose(@NotNull String owner, @NotNull Key key, @NotNull UnaryOperator<T> wrapper);

    default @NotNull T compose(@NotNull Plugin owner, @NotNull Key key, @NotNull UnaryOperator<T> wrapper) {
        return this.compose(owner.getName(), key, wrapper);
    }

    /**
     * @return whether {@code alias} is an alias pointing to the entry {@code key}
     */
    boolean isAliasOf(@NotNull Key alias, @NotNull Key key);

    /**
     * Makes {@code from} another name of the entry {@code to}.
     *
     * @throws RegistrationException if the registry is frozen, {@code from} is taken, or {@code to} does not exist
     */
    void alias(@NotNull String owner, @NotNull Key from, @NotNull Key to);

    boolean contains(@NotNull Key id);

    /**
     * Removes an entry and every name pointing to it, or a single alias.
     *
     * @param id the key of the entry, or an alias
     * @return whether something was removed
     * @throws RegistrationException if the registry is frozen
     */
    boolean unregister(@NotNull Key id);

    /**
     * Removes every entry and alias registered by an owner.
     *
     * @param owner the name the entries were registered with
     * @return how many entries and aliases were removed
     * @throws RegistrationException if the registry is frozen
     */
    int unregisterAll(@NotNull String owner);

    default int unregisterAll(@NotNull Plugin owner) {
        return this.unregisterAll(owner.getName());
    }
}
