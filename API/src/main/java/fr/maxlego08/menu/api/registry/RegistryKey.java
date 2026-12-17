package fr.maxlego08.menu.api.registry;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * A reference to an entry of a registry, resolved lazily with {@link #resolve(RegistryAccess)}.
 *
 * @param registry the registry holding the entry
 * @param id       the key or alias of the entry
 * @param <T>      the type of the entry
 */
public record RegistryKey<T extends Keyed>(@NotNull RegistryType<T> registry, @NotNull Key id) {

    /**
     * Creates a reference.
     *
     * @param registry the registry holding the entry
     * @param id       the key or alias of the entry
     * @param <T>      the type of the entry
     * @return the reference
     */
    public static <T extends Keyed> @NotNull RegistryKey<T> of(@NotNull RegistryType<T> registry, @NotNull Key id) {
        return new RegistryKey<>(registry, id);
    }

    /**
     * Looks the entry up in its registry.
     *
     * @param access the registries to read
     * @return the entry, or empty if it is not registered
     * @throws IllegalArgumentException if {@code access} has no such registry
     */
    public @NotNull Optional<T> resolve(@NotNull RegistryAccess access) {
        return access.registry(this.registry).get(this.id);
    }

    @Override
    public @NotNull String toString() {
        return this.registry + "/" + this.id.asString();
    }
}