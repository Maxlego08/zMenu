package fr.maxlego08.menu.api.resolvable.paper;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import io.papermc.paper.registry.tag.TagKey;
import org.bukkit.Keyed;
import org.bukkit.Registry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A tag of a registry, written {@code #namespace:key}; resolves to null when the tag does not exist.
 *
 * @param registryKey the registry
 * @param tag         the tag key
 * @param <T>         the registry entry type
 */
public record TagKeySetResolvable<T extends Keyed>(
        @NotNull RegistryKey<T> registryKey,
        @NotNull TagKeyResolvable<T> tag
) implements Resolvable<RegistryKeySet<T>> {

    /**
     * Reads a tag.
     *
     * @param registryKey the registry
     * @param value       The tag, with or without its leading {@code #}.
     * @param <T>         the registry entry type
     * @return the resolvable
     */
    public static <T extends Keyed> @NotNull TagKeySetResolvable<T> of(@NotNull RegistryKey<T> registryKey, @NotNull String value) {
        String key = value.startsWith("#") ? value.substring(1) : value;
        return new TagKeySetResolvable<>(registryKey, ResolvableRegistryKey.tagKey(registryKey, key));
    }

    @Override
    public @Nullable RegistryKeySet<T> resolve(@NotNull BuildContext context) {
        TagKey<T> tagKey = this.tag.resolve(context);
        if (tagKey == null) return null;
        Registry<T> registry = RegistryAccess.registryAccess().getRegistry(this.registryKey);
        return registry.hasTag(tagKey) ? registry.getTag(tagKey) : null;
    }

    @Override
    public @NotNull Object serialize() {
        return "#" + this.tag.serialize();
    }
}
