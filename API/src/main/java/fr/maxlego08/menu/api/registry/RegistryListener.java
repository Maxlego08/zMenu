package fr.maxlego08.menu.api.registry;

import fr.maxlego08.menu.api.registry.reload.ReloadReport;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

/**
 * Told about the changes of one registry, once each change is readable. Add it with
 * {@link RegistryManager#listen(RegistryType, RegistryListener)}; every method does nothing unless
 * overridden.
 *
 * <p>Static and open registries call {@link #onRegister}, {@link #onReplace} and
 * {@link #onUnregister}; reloadable registries call {@link #onReload} instead. Methods run on the
 * thread that made the change.</p>
 *
 * @param <T> the type of the entries
 */
public interface RegistryListener<T extends Keyed> {

    /**
     * An entry or an alias was registered.
     *
     * @param key   the key of the entry, or the alias
     * @param value the entry
     * @param owner the owner of the entry or the alias
     */
    default void onRegister(@NotNull Key key, @NotNull T value, @NotNull String owner) {
    }

    /**
     * An entry was replaced or wrapped, or came back because the owner of its replacement was removed.
     *
     * @param key      the key of the entry
     * @param previous the entry before
     * @param value    the entry now
     * @param owner    the owner of the entry now
     */
    default void onReplace(@NotNull Key key, @NotNull T previous, @NotNull T value, @NotNull String owner) {
    }

    /**
     * An entry or an alias was removed. Removing an entry also removes its aliases, without a call
     * for each of them.
     *
     * @param key   the key of the entry, or the alias
     * @param value the entry
     */
    default void onUnregister(@NotNull Key key, @NotNull T value) {
    }

    /**
     * A reloadable registry was reloaded or updated; {@link ReloadReport#applied()} tells whether
     * the new snapshot is live.
     *
     * @param report what was found
     */
    default void onReload(@NotNull ReloadReport report) {
    }
}
