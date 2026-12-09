package fr.maxlego08.menu.api.resolvable.bukkit;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/**
 * Builds {@link ResolvableRegistryEntry} instances that look keys up in a Paper registry.
 */
public final class ResolvableRegistry {

    private ResolvableRegistry() {}

    /**
     * Returns a function that looks a key up in the registry; it returns null for an unknown key or an unavailable
     * registry.
     *
     * @param registryKey the registry
     * @param <T>         the registry entry type
     * @return the lookup function
     */
    @NotNull
    public static <T extends Keyed> Function<NamespacedKey, @Nullable T> resolverFor(
            @NotNull RegistryKey<T> registryKey
    ) {
        return key -> {
            try {
                return RegistryAccess.registryAccess().getRegistry(registryKey).get(key);
            } catch (Exception e) {
                return null;
            }
        };
    }

    /**
     * Reads a configured string: a fixed entry when it is a known key of the registry, an expression otherwise.
     *
     * @param value       the configured string
     * @param registryKey the registry
     * @param <T>         the registry entry type
     * @return the resolvable
     */
    @NotNull
    public static <T extends Keyed> ResolvableRegistryEntry<T> auto(
            @NotNull String value,
            @NotNull RegistryKey<T> registryKey
    ) {
        return ResolvableRegistryEntry.auto(value, resolverFor(registryKey));
    }

    /**
     * Like {@link #auto(String, RegistryKey)}, but returns null for a null string.
     *
     * @param value       the configured string, may be null
     * @param registryKey the registry
     * @param <T>         the registry entry type
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null, _ -> null; !null, _ -> !null")
    public static <T extends Keyed> ResolvableRegistryEntry<T> autoOrNull(
            @Nullable String value,
            @NotNull RegistryKey<T> registryKey
    ) {
        if (value == null) return null;
        return auto(value, registryKey);
    }

    /**
     * Creates a resolvable holding a fixed entry.
     *
     * @param value       the entry
     * @param registryKey the registry
     * @param <T>         the registry entry type
     * @return the resolvable
     */
    @NotNull
    public static <T extends Keyed> ResolvableRegistryEntry<T> ofValue(
            @NotNull T value,
            @NotNull RegistryKey<T> registryKey
    ) {
        return ResolvableRegistryEntry.ofValue(value, resolverFor(registryKey));
    }

    /**
     * Like {@link #ofValue}, but only for a value registered in the registry, so that it can be written back by key.
     *
     * @param value       the entry
     * @param registryKey the registry
     * @param <T>         the registry entry type
     * @return the resolvable, or null when the value is not registered (such as a direct holder) or the registry is
     * unavailable
     */
    @Nullable
    public static <T extends Keyed> ResolvableRegistryEntry<T> ofRegisteredOrNull(
            @NotNull T value,
            @NotNull RegistryKey<T> registryKey
    ) {
        try {
            Registry<T> registry = RegistryAccess.registryAccess().getRegistry(registryKey);
            NamespacedKey key = registry.getKey(value);
            if (key == null || !value.equals(registry.get(key))) return null;
        } catch (Exception e) {
            return null;
        }
        return ofValue(value, registryKey);
    }

    /**
     * Creates a resolvable holding a placeholder expression, looked up in the registry at each build.
     *
     * @param expression  the expression
     * @param registryKey the registry
     * @param <T>         the registry entry type
     * @return the resolvable
     */
    @NotNull
    public static <T extends Keyed> ResolvableRegistryEntry<T> ofExpression(
            @NotNull String expression,
            @NotNull RegistryKey<T> registryKey
    ) {
        return ResolvableRegistryEntry.ofExpression(expression, resolverFor(registryKey));
    }
}
