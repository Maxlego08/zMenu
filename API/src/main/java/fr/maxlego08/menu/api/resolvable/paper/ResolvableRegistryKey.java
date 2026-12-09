package fr.maxlego08.menu.api.resolvable.paper;

import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Keyed;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Builds resolvable typed keys and tag keys of a Paper registry. The keys are not checked against the registry.
 */
public final class ResolvableRegistryKey {

    private ResolvableRegistryKey() {}

    /**
     * Reads a typed key: a fixed key when the string is a valid key, an expression otherwise.
     *
     * @param registryKey the registry
     * @param value       the configured key
     * @param <T>         the registry entry type
     * @return the resolvable
     */
    @NotNull
    public static <T extends Keyed> TypedKeyResolvable<T> typedKey(
            @NotNull RegistryKey<T> registryKey,
            @NotNull String value
    ) {
        return TypedKeyResolvable.auto(value, registryKey);
    }

    /**
     * Like {@link #typedKey}, but returns null for a null string.
     *
     * @param registryKey the registry
     * @param value       the configured key, may be null
     * @param <T>         the registry entry type
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("_, null -> null; _, !null -> !null")
    public static <T extends Keyed> TypedKeyResolvable<T> typedKeyOrNull(
            @NotNull RegistryKey<T> registryKey,
            @Nullable String value
    ) {
        if (value == null) return null;
        return typedKey(registryKey, value);
    }

    /**
     * Reads a tag key (without its leading {@code #}): a fixed key when the string is a valid key, an expression
     * otherwise.
     *
     * @param registryKey the registry
     * @param value       the configured tag key
     * @param <T>         the registry entry type
     * @return the resolvable
     */
    @NotNull
    public static <T extends Keyed> TagKeyResolvable<T> tagKey(
            @NotNull RegistryKey<T> registryKey,
            @NotNull String value
    ) {
        return TagKeyResolvable.auto(value, registryKey);
    }

    /**
     * Like {@link #tagKey}, but returns null for a null string.
     *
     * @param registryKey the registry
     * @param value       the configured tag key, may be null
     * @param <T>         the registry entry type
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("_, null -> null; _, !null -> !null")
    public static <T extends Keyed> TagKeyResolvable<T> tagKeyOrNull(
            @NotNull RegistryKey<T> registryKey,
            @Nullable String value
    ) {
        if (value == null) return null;
        return tagKey(registryKey, value);
    }
}
