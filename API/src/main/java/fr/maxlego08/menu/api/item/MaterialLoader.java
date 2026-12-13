package fr.maxlego08.menu.api.item;

import fr.maxlego08.menu.api.ZMenuKeys;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Documentation: <a href="https://docs.zmenu.dev/api/create-material-loader">here</a>
 * <p>The MaterialLoader interface defines methods for loading an {@link ItemStack} from a configuration.</p>
 */
public abstract class MaterialLoader implements Keyed {

    private final String key;

    /**
     * Creates the loader.
     *
     * @param key the key used in the {@code material} option, as {@code key:value}
     */
    public MaterialLoader(@NotNull String key) {
        this.key = key;
    }

    /**
     * Returns the key used to load the ItemStack.
     *
     * @return The key.
     */
    @Contract(pure = true)
    @NotNull
    public String getKey() {
        return this.key;
    }

    /**
     * The key of this loader in {@link fr.maxlego08.menu.api.registry.Registries#MATERIAL_LOADER},
     * read from {@link #getKey()} like the prefix of a material written in a file
     * ({@code itemsadder} in {@code itemsadder:ruby}).
     *
     * @return the key
     */
    @Override
    public @NotNull Key key() {
        return ZMenuKeys.parse(this.key);
    }

    /**
     * Loads an ItemStack based on the provided configuration.
     *
     * @param player         The player.
     * @param configuration  The current configuration.
     * @param path           The current path.
     * @param materialString The material as a String.
     * @return The loaded ItemStack.
     */
    @Nullable
    public abstract ItemStack load(@NotNull Player player, @Nullable YamlConfiguration configuration,@NotNull String path,@NotNull String materialString);

    /**
     * Whether an item built from a material of this loader, written without placeholders, can be kept and given to
     * every player until the next reload instead of being built again on each render. Return {@code true} only when
     * {@link #load} ignores the player and gives the same item for the same material string every time. A {@code null}
     * result is never kept, so a plugin that has not loaded its items yet is asked again.
     *
     * @return true when the built item can be cached; false by default
     */
    @Contract(pure = true)
    public boolean isCacheable() {
        return false;
    }

    /**
     * Builds the item of a material without a player, to find what it looks like: dialog canvases draw a
     * {@code material} of this loader with the icon of this item's {@code item_model} and {@code custom_model_data},
     * read from the server's resource pack, and can draw it as the real item. Called when the canvas pack is
     * generated, so a plugin that loads its items later is asked again at the next generation.
     *
     * @param material The material without the loader's key, as given to {@link #load}.
     * @return The item, or null when it is unknown or this loader cannot build it without a player (the default).
     */
    public @Nullable ItemStack icon(@NotNull String material) {
        return null;
    }

}
