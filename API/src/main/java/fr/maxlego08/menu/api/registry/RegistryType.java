package fr.maxlego08.menu.api.registry;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

/**
 * Identifies a registry: its key, the type of its values and how it accepts entries.
 *
 * @param key       the key of the registry
 * @param valueType the class of the values, used to check what is registered
 * @param kind      how the registry accepts entries
 * @param <T>       the type of the values
 */
public record RegistryType<T extends Keyed>(@NotNull Key key, @NotNull Class<? super T> valueType, @NotNull Kind kind) implements Keyed {

    /**
     * How a registry accepts entries over the server lifetime.
     */
    public enum Kind {
        /**
         * Filled while plugins enable, then frozen for the server lifetime once the server has
         * finished loading ({@code ServerLoadEvent}): after that, registering, replacing or removing
         * an entry throws a {@link RegistrationException}. None of zMenu's registries is static; an
         * addon may create one with {@link RegistryManager#create(RegistryType)} when it caches the
         * content and needs it to stay fixed.
         */
        STATIC,
        /** Rebuilt from providers on every reload and swapped atomically. */
        RELOADABLE,
        /**
         * Accepts entries for the whole server lifetime; the entries of a plugin are removed when it
         * disables, so that a plugin reloaded at runtime can register them again.
         */
        OPEN
    }

    /**
     * Creates the type of a {@link Kind#STATIC} registry.
     *
     * @param key       the key of the registry
     * @param valueType the class of the values
     * @param <T>       the type of the values
     * @return the registry type
     */
    public static <T extends Keyed> @NotNull RegistryType<T> createStatic(@NotNull Key key, @NotNull Class<? super T> valueType) {
        return new RegistryType<>(key, valueType, Kind.STATIC);
    }

    /**
     * Creates the type of an {@link Kind#OPEN} registry.
     *
     * @param key       the key of the registry
     * @param valueType the class of the values
     * @param <T>       the type of the values
     * @return the registry type
     */
    public static <T extends Keyed> @NotNull RegistryType<T> createOpen(@NotNull Key key, @NotNull Class<? super T> valueType) {
        return new RegistryType<>(key, valueType, Kind.OPEN);
    }

    /**
     * Creates the type of a {@link Kind#RELOADABLE} registry.
     *
     * @param key       the key of the registry
     * @param valueType the class of the values
     * @param <T>       the type of the values
     * @return the registry type
     */
    public static <T extends Keyed> @NotNull RegistryType<T> createReloadable(@NotNull Key key, @NotNull Class<? super T> valueType) {
        return new RegistryType<>(key, valueType, Kind.RELOADABLE);
    }

    /**
     * Tells whether this registry is rebuilt on every reload.
     *
     * @return whether the kind is {@link Kind#RELOADABLE}
     */
    public boolean isReloadable() {
        return this.kind == Kind.RELOADABLE;
    }

    /**
     * Tells whether this registry accepts entries for the whole server lifetime.
     *
     * @return whether the kind is {@link Kind#OPEN}
     */
    public boolean isOpen() {
        return this.kind == Kind.OPEN;
    }

    @Override
    public @NotNull String toString() {
        return this.key.asString();
    }
}
