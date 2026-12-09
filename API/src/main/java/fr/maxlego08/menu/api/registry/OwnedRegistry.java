package fr.maxlego08.menu.api.registry;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.function.UnaryOperator;

/**
 * A {@link WritableRegistry} seen by one addon, given by {@link RegistrationContext#registry(RegistryType)}: every
 * entry, alias, replacement and wrapper it adds is owned by the addon, removed (or undone) when the addon disables.
 *
 * @param <T> the entry type
 */
@ApiStatus.NonExtendable
public interface OwnedRegistry<T extends Keyed> extends KeyedRegistry<T> {

    /**
     * Registers an entry.
     *
     * @param value   the entry
     * @param aliases other keys that find it
     * @param <V>     the type of the entry
     * @return the entry
     * @throws RegistrationException if a key is already taken
     */
    <V extends T> @NotNull V register(@NotNull V value, @NotNull Key... aliases);

    /**
     * Replaces the entry with the same key; it comes back when the addon disables.
     *
     * @param value the new entry, registered under its own key
     * @return the entry replaced
     */
    @NotNull T replace(@NotNull T value);

    /**
     * Registers an entry, or replaces the one with the same key.
     *
     * @param value the entry
     * @param <V>   the type of the entry
     * @return the entry
     */
    <V extends T> @NotNull V registerOrReplace(@NotNull V value);

    /**
     * Wraps the entry of a key, as {@link WritableRegistry#compose(String, Key, UnaryOperator)}.
     *
     * @param key     the key of the entry to wrap
     * @param wrapper builds the new entry from the current one
     * @return the wrapped entry now registered
     */
    @NotNull T compose(@NotNull Key key, @NotNull UnaryOperator<T> wrapper);

    /**
     * Removes an entry, whoever registered it.
     *
     * @param key the key of the entry
     * @return whether there was one
     */
    boolean unregister(@NotNull Key key);
}
