package fr.maxlego08.menu.api.registry;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Optional;

/**
 * Read access to every registry, by type or by key.
 */
@ApiStatus.NonExtendable
public interface RegistryAccess {
    /**
     * Returns a registry.
     *
     * @param type the type of the registry
     * @param <T>  the type of the values
     * @return the registry
     * @throws IllegalArgumentException if no such registry exists
     */
    <T extends Keyed> @NotNull KeyedRegistry<T> registry(@NotNull RegistryType<T> type);

    /**
     * Finds a registry by the key of its type.
     *
     * @param registryKey the key of the registry, {@link RegistryType#key()}
     * @return the registry, or empty if none has this key
     */
    @NotNull Optional<KeyedRegistry<?>> find(@NotNull Key registryKey);

    /**
     * Returns the types of every registry that exists.
     *
     * @return the registry types
     */
    @NotNull Collection<RegistryType<?>> types();
}
