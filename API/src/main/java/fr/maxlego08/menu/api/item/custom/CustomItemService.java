package fr.maxlego08.menu.api.item.custom;

import fr.maxlego08.menu.api.item.custom.mechanic.MechanicFactory;
import fr.maxlego08.menu.api.item.custom.mechanic.MechanicListener;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.Optional;
import java.util.Set;

/**
 * Manages the custom items defined in the {@code items/} folder and their mechanics. Custom items are tagged with their id in the
 * persistent data container. When the custom items feature is disabled, every method does nothing.
 */
public interface CustomItemService {

    /**
     * Loads the mechanics, then the custom items.
     */
    void loadAll();

    /**
     * Loads every custom item file of the {@code items/} folder, creating the folder if needed.
     */
    void loadCustomItems();

    /**
     * Loads the custom items of one file.
     *
     * @param file the YAML file
     */
    void loadCustomItem(File file);

    /**
     * Forgets the loaded items and the mechanics attached to them, then loads the items again.
     */
    void reloadCustomItems();

    /**
     * Returns whether a custom item has this id.
     *
     * @param itemId the item id
     * @return {@code true} if the item exists
     */
    boolean isCustomItem(String itemId);

    /**
     * Returns whether an item is tagged as a custom item.
     *
     * @param itemStack the item
     * @return {@code true} if the item carries a custom item id
     */
    boolean isCustomItem(ItemStack itemStack);

    /**
     * Returns the custom item id an item is tagged with.
     *
     * @param itemStack the item
     * @return the id, or empty if the item is not a custom item
     */
    Optional<String> getItemId(ItemStack itemStack);

    /**
     * Returns the ids of the loaded custom items.
     *
     * @return the ids
     */
    Set<String> getItemIds();

    /**
     * Registers the Bukkit listener of a mechanic. A second listener for the same mechanic id is ignored.
     *
     * @param plugin     the plugin registering the listener
     * @param mechanicId the mechanic id
     * @param listener   the listener
     */
    void registerListeners(Plugin plugin, String mechanicId, MechanicListener listener);

    /**
     * Unregisters every mechanic listener from Bukkit.
     */
    void unloadListeners();

    /**
     * Finds a mechanic by the id written in a custom item file.
     *
     * @param mechanicId the id of the mechanic
     * @return the factory, if one has this id
     */
    Optional<MechanicFactory<?>> getMechanicFactory(String mechanicId);

    /**
     * Builds a custom item for a player, without giving it.
     *
     * @param player the player who gets it, stored on the item as its owner unless the item says not to
     * @param itemId the custom item id
     * @return the item, or null when no custom item has this id
     * @since 1.2.0.0
     */
    @Nullable ItemStack createItem(@NotNull Player player, @NotNull String itemId);

    /**
     * Builds a custom item for a player and adds it to their inventory, unless a mechanic listener cancels it.
     * An unknown id is logged and ignored.
     *
     * @param player the player
     * @param itemId the custom item id
     */
    void giveItem(Player player, String itemId);

    /**
     * Rebuilds the custom items in a player's inventory so they match their current definition, keeping their amount.
     * Items whose definition skips updates are left as is.
     *
     * @param player the player
     */
    void executeCheckInventoryItems(Player player);
}
