package fr.maxlego08.menu.api.menu;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.animation.slot.AnimationManager;
import fr.maxlego08.menu.api.animation.slot.SlotAnimationLoader;
import fr.maxlego08.menu.api.button.GenericPaginationButton;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.event.FastEvent;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.pagination.PaginationManager;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.RegistryManager;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import net.kyori.adventure.key.Key;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * <p>Inventory Management:</p>
 * <ul>
 *     <li>Loading</li>
 *     <li>Deletion</li>
 *     <li>Opening</li>
 *     <li>etc...</li>
 * </ul>
 * <p>API example here: <a href="https://docs.zmenu.dev/api/create-inventory">https://docs.zmenu.dev/api/create-inventory</a></p>
 */
public interface MenuService extends Listener {

    /**
     * Loads an inventory. The plugin will retrieve the resource of
     * your plugin to save it if it does not exist.
     *
     * @param plugin   The plugin loading the inventory.
     * @param fileName Name of the file where the inventory is located.
     * @return New {@link Menu}. Null if the loading of the inventory has been disabled in the config.
     * @throws InventoryException Error loading inventory.
     */
    Menu loadInventoryOrSaveResource(Plugin plugin, String fileName) throws InventoryException;

    /**
     * Loads an inventory. The plugin will retrieve the resource of
     * your plugin to save it if it does not exist. You must add the class of
     * your plugin as a parameter. More information about custom class <a href="https://docs.zmenu.dev/api/create-inventory#load-custom-inventory">here</a>
     *
     * @param plugin   The plugin loading the inventory.
     * @param fileName Name of the file where the inventory is located.
     * @param classz   Class that will be used for the inventory; by default, it will be ZInventory.
     * @return New {@link Menu}. Null if the loading of the inventory has been disabled in the config.
     * @throws InventoryException Error loading inventory.
     */
    Menu loadInventoryOrSaveResource(Plugin plugin, String fileName, Class<? extends Menu> classz) throws InventoryException;

    /**
     * Loads an inventory from a file. You must add the class of
     * your plugin as a parameter. More information about custom class <a href="https://docs.zmenu.dev/api/create-inventory#load-custom-inventory">here</a>
     *
     * @param plugin   The plugin loading the inventory.
     * @param fileName Name of the file where the inventory is located.
     * @param classz   Class that will be used for the inventory; by default, it will be ZInventory.
     * @return New {@link Menu}.
     * @throws InventoryException Error loading inventory.
     */
    Menu loadInventory(Plugin plugin, String fileName, Class<? extends Menu> classz) throws InventoryException;

    /**
     * Loads an inventory from a file. You must add the class of
     * your plugin as a parameter.
     *
     * @param plugin The plugin loading the inventory.
     * @param file   File where the inventory is located.
     * @param classz Class that will be used for the inventory; by default, it will be ZInventory.
     * @return New {@link Menu}.
     * @throws InventoryException Error loading inventory.
     */
    Menu loadInventory(Plugin plugin, File file, Class<? extends Menu> classz) throws InventoryException;

    /**
     * Loads an inventory from a file. You must add the class of
     * your plugin as a parameter.
     *
     * @param plugin   The plugin loading the inventory.
     * @param fileName Name of the file where the inventory is located.
     * @return New {@link Menu}.
     * @throws InventoryException Error loading inventory.
     */
    Menu loadInventory(Plugin plugin, String fileName) throws InventoryException;

    /**
     * Loads an inventory from a file. You must add the class of
     * your plugin as a parameter.
     *
     * @param plugin The plugin loading the inventory.
     * @param file   File where the inventory is located.
     * @return New {@link Menu}.
     * @throws InventoryException Error loading inventory.
     */
    Menu loadInventory(Plugin plugin, File file) throws InventoryException;

    /**
     * Returns an inventory by its key, {@code plugin:file}.
     *
     * <p>Build the key with {@link ZMenuKeys#fileKey(String, String)}, or read a reference written
     * by a user with {@link #findInventory(String)}.</p>
     *
     * @param key the key of the inventory
     * @return Optional of {@link Menu}.
     */
    Optional<Menu> getInventory(@NotNull Key key);

    /**
     * Returns the keys of every loaded inventory.
     *
     * @return the keys, {@code plugin:file}
     */
    Set<Key> getInventoryKeys();

    /**
     * Returns a collection of all loaded inventories.
     *
     * @return Collection of {@link Menu}.
     */
    Collection<Menu> getInventories();

    /**
     * Returns a collection of inventories loaded from a specific plugin.
     *
     * @param plugin The plugin.
     * @return Inventories.
     */
    Collection<Menu> getInventories(Plugin plugin);

    /**
     * Finds an inventory from a reference written by a user, in a file or a command:
     * {@code plugin:file} is looked up exactly, while a plain {@code file} is looked up in zMenu
     * first, then in the other plugins.
     *
     * <p>With {@code enable-inventory-paths}, a plain reference only names an inventory of zMenu,
     * by its path inside the inventories folder: {@code shop} or {@code admin/shop}. An inventory
     * of another plugin needs {@code plugin:file}.</p>
     *
     * @param inventoryName the reference
     * @return Optional of {@link Menu}.
     * @see ZMenuKeys#inventoryKey(String)
     */
    Optional<Menu> findInventory(@NotNull String inventoryName);

    /**
     * Deletes an inventory.
     *
     * @param inventory {@link Menu} to be deleted.
     */
    void deleteInventory(Menu inventory);

    /**
     * Deletes an inventory by its key.
     *
     * @param key the key of the inventory
     * @return True if the inventory has been deleted.
     */
    boolean deleteInventory(@NotNull Key key);

    /**
     * Deletes all inventories loaded from a plugin.
     *
     * @param plugin The plugin.
     */
    void deleteInventories(Plugin plugin);

    /**
     * Opens an inventory for a player.
     *
     * @param player    Player to whom the inventory must be opened.
     * @param inventory The inventory to be opened.
     */
    void openInventory(Player player, Menu inventory);

    /**
     * Opens an inventory for a player on a specific page.
     *
     * @param player    Player to whom the inventory must be opened.
     * @param inventory The inventory to be opened.
     * @param page      Inventory page.
     */
    void openInventory(Player player, Menu inventory, int page);

    /**
     * Opens an inventory for a player on a specific page with old inventories.
     *
     * @param player         Player to whom the inventory must be opened.
     * @param inventory      The inventory to be opened.
     * @param page           Inventory page.
     * @param oldInventories List of old inventories.
     */
    void openInventory(Player player, Menu inventory, int page, List<Menu> oldInventories);

    /**
     * Opens an inventory for a player on a specific page with its old inventories.
     *
     * @param player    Player to whom the inventory must be opened.
     * @param inventory The inventory to be opened.
     * @param page      Inventory page.
     */
    void openInventoryWithOldInventories(Player player, Menu inventory, int page);

    /**
     * Loads inventories of the plugin.
     */
    void loadInventories();

    /**
     * Opens an inventory by its key. When it does not exist, the player's inventory is closed and
     * they are told so.
     *
     * @param player Player who will open the inventory.
     * @param key    the key of the inventory
     */
    void openInventory(Player player, @NotNull Key key);

    /**
     * Opens an inventory by its key, on a page.
     *
     * @param player Player who will open the inventory.
     * @param key    the key of the inventory
     * @param page   The page number of the inventory to open.
     */
    void openInventory(Player player, @NotNull Key key, int page);

    /**
     * Reloads the configuration of an inventory.
     *
     * @param inventory The inventory that needs to be reloaded.
     */
    void reloadInventory(Menu inventory);

    /**
     * Gets the current open inventory of a player.
     *
     * @param player Player whose inventory is checked.
     * @return Optional of inventory.
     */
    Optional<Menu> getCurrentPlayerInventory(Player player);

    /**
     * Unregisters a FastEvent listener.
     *
     * @param plugin The plugin.
     */
    void unregisterListener(Plugin plugin);

    /**
     * Adds a FastEvent listener, which is faster than Bukkit events.
     *
     * @param plugin    The plugin.
     * @param fastEvent The fastEvent.
     */
    void registerFastEvent(Plugin plugin, FastEvent fastEvent);

    /**
     * Gets the FastEvents.
     *
     * @return Listeners.
     */
    Collection<FastEvent> getFastEvents();

    /**
     * Opens the player’s current inventory again.
     *
     * @param player The player.
     */
    void updateInventory(Player player);

    /**
     * Opens the player’s current inventory again if the plugin is the same.
     *
     * @param player The player.
     * @param plugin The plugin.
     */
    void updateInventory(Player player, Plugin plugin);

    /**
     * Opens the player's inventory with the Player's current page.
     *
     * @param player The player.
     */
    void updateInventoryCurrentPage(Player player);

    /**
     * Retrieves a fake inventory for testing or simulation purposes.
     *
     * @return An instance of {@link InventoryEngine} representing the fake inventory.
     */
    InventoryEngine getFakeInventory();

    void registerInventoryListener(MenuListener inventoryListener);

    void unregisterInventoryListener(MenuListener inventoryListener);

    List<MenuListener> getInventoryListeners();

    /**
     * Gets the plugin this manager belongs to.
     *
     * @return the plugin
     */
    MenuPlugin getPlugin();

    /**
     * Provides access to the pagination manager for handling paginated content in inventories.
     *
     * <p>The PaginationManager is responsible for managing multi-page inventory displays,
     * allowing buttons to paginate through large collections of items or data. It tracks
     * the current page for each player and manages navigation between pages.</p>
     *
     * <p>This is typically used in conjunction with {@link GenericPaginationButton} or
     * other paginated button implementations to display collections that exceed a single
     * inventory page's capacity.</p>
     *
     * <p>Example usage:</p>
     * <pre>{@code
     * PaginationManager manager = inventoryManager.getPaginationManager();
     * // Use manager to control pagination state
     * }</pre>
     *
     * @return An instance of {@link PaginationManager} for managing pagination state in inventories.
     * @see GenericPaginationButton
     * @see PaginationManager
     */
    PaginationManager getPaginationManager();

    /**
     * Gets the manager holding the named animations: the files of the {@code animations} folder and
     * the ones registered by plugins.
     *
     * <p>Use it to fetch an animation, or to register one of your own:</p>
     *
     * <pre>
     * inventoryManager.getAnimationManager().registerAnimation(plugin, new Animation(Key.key("myplugin", "my_animation"), settings));
     * </pre>
     *
     * @return The animation manager.
     * @see AnimationManager
     */
    AnimationManager getAnimationManager();

    /**
     * Gets every registry of zMenu, such as the animations an inventory may use as its {@code type}.
     *
     * <p>Read an entry, and register your own from your {@code onEnable}:</p>
     *
     * <pre>
     * inventoryManager.getRegistries().registry(Registries.SLOT_ANIMATION).get(ZMenuKeys.key("spiral"));
     * inventoryManager.getRegistries().writable(Registries.MY_REGISTRY).register(plugin, myEntry);
     * </pre>
     *
     * <p>zMenu's registries accept entries at any time, even after the server has finished loading,
     * and forget those of a plugin when it disables. Only a {@link fr.maxlego08.menu.api.registry.RegistryType.Kind#STATIC static}
     * registry, which an addon may create, stops accepting entries once the server has finished loading.</p>
     *
     * @return The registries.
     * @see fr.maxlego08.menu.api.registry.Registries
     */
    RegistryManager getRegistries();

    /**
     * Registers an animation menus may use as their {@code type}, under its key and its aliases.
     * Call it from your {@code onEnable}, or later; the animation is removed when your plugin disables:
     *
     * <pre>
     * inventoryManager.registerSlotAnimation(plugin, new MyAnimationLoader());
     * </pre>
     *
     * @param plugin the plugin registering it, shown when two animations share a name
     * @param loader the loader
     * @throws fr.maxlego08.menu.api.registry.RegistrationException if a name is taken
     */
    default void registerSlotAnimation(@NotNull Plugin plugin, @NotNull SlotAnimationLoader loader) {
        WritableRegistry<SlotAnimationLoader> registry = this.getRegistries().writable(Registries.SLOT_ANIMATION);
        registry.register(plugin, loader);
        for (Key alias : loader.aliases()) {
            registry.alias(plugin.getName(), alias, loader.key());
        }
    }
}
