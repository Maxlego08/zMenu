package fr.maxlego08.menu.api.menu;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.ApiStatus;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.animation.slot.AnimationManager;
import fr.maxlego08.menu.api.animation.slot.SlotAnimationLoader;
import fr.maxlego08.menu.api.button.GenericPaginationButton;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.api.menu.pagination.PaginationManager;
import fr.maxlego08.menu.api.menu.session.MenuSession;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.type.MenuType;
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
import java.util.UUID;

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
     * Starts a chest-like menu built from code. The menu is not registered: open it directly, or load it from a file
     * to have it registered.
     *
     * @param type     its type, from {@link fr.maxlego08.menu.api.registry.Registries#MENU_TYPE}
     * @param owner    the plugin it belongs to
     * @param fileName the name it is known by, its key is built from it and the owner
     * @return a builder with the defaults of a menu file
     */
    @NotNull ContainerMenu.Builder newContainerMenu(@NotNull MenuType type, @NotNull Plugin owner, @NotNull String fileName);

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
     * Opens a menu. This is the only way menus are opened: every other {@code open} method builds a request and
     * calls this one. Fires {@link fr.maxlego08.menu.api.event.MenuOpenEvent}, whose listeners may change
     * or cancel the request, then updates the player's {@link MenuSession}. A player who is no longer online gets
     * {@link OpenResult#FAILED}, without the event.
     *
     * @param request what to open
     * @return what came of it
     */
    @NotNull OpenResult open(@NotNull MenuOpenRequest request);

    /**
     * Opens a menu on page 1, with an empty history.
     *
     * @param player the player
     * @param menu   the menu
     * @return what came of it
     */
    default @NotNull OpenResult open(@NotNull Player player, @NotNull Menu menu) {
        return this.open(MenuOpenRequest.of(player, menu));
    }

    /**
     * Opens a menu on a page, with an empty history.
     *
     * @param player the player
     * @param menu   the menu
     * @param page   the page, from 1
     * @return what came of it
     */
    default @NotNull OpenResult open(@NotNull Player player, @NotNull Menu menu, int page) {
        return this.open(MenuOpenRequest.builder(player, menu).page(page).build());
    }

    /**
     * Opens a menu by its key. When it does not exist, the player's inventory is closed and they are told so.
     *
     * @param player the player
     * @param key    the key of the menu
     * @return what came of it, {@link OpenResult#FAILED} for an unknown menu
     */
    default @NotNull OpenResult open(@NotNull Player player, @NotNull Key key) {
        return this.open(player, key, 1);
    }

    /**
     * Opens a menu by its key on a page. When it does not exist, the player's inventory is closed and they are told
     * so.
     *
     * @param player the player
     * @param key    the key of the menu
     * @param page   the page, from 1
     * @return what came of it, {@link OpenResult#FAILED} for an unknown menu
     */
    @NotNull OpenResult open(@NotNull Player player, @NotNull Key key, int page);

    /**
     * Opens a menu from the one the player sees: the current menu and page are added to the history, so "back"
     * returns to them.
     *
     * @param player the player
     * @param menu   the menu to open
     * @param page   its page, from 1
     * @return what came of it
     */
    default @NotNull OpenResult openFromCurrent(@NotNull Player player, @NotNull Menu menu, int page) {
        return this.open(MenuOpenRequest.builder(player, menu).page(page).history(this.session(player).historyForNextMenu()).build());
    }

    /**
     * Opens another page of the menu the player sees, keeping the history.
     *
     * @param player the player
     * @param page   the page, from 1
     * @return what came of it, {@link OpenResult#FAILED} when no menu is open
     */
    @NotNull OpenResult openPage(@NotNull Player player, int page);

    /**
     * Opens the previous menu of the history, on the page the player left it.
     *
     * @param player the player
     * @return what came of it, {@link OpenResult#FAILED} when the history is empty
     */
    @NotNull OpenResult back(@NotNull Player player);

    /**
     * Opens the first menu of the history on page 1 and clears the history.
     *
     * @param player the player
     * @return what came of it, {@link OpenResult#FAILED} when the history is empty
     */
    @NotNull OpenResult home(@NotNull Player player);

    /**
     * Opens the menu the player sees again, on the same page with the same history.
     *
     * @param player the player
     */
    void reopen(@NotNull Player player);

    /**
     * Opens the menu the player sees again when it belongs to a plugin.
     *
     * @param player the player
     * @param plugin the plugin that owns the menu
     */
    void reopen(@NotNull Player player, @NotNull Plugin plugin);

    /**
     * Returns the session of a player.
     *
     * @param player the player
     * @return the session of the player, created when they have none; for a player who is no longer online and has
     * none, an empty session that is not kept
     */
    @NotNull MenuSession session(@NotNull Player player);

    /**
     * Finds the session of a player without creating one.
     *
     * @param playerId the player
     * @return the session of the player, when they have one
     */
    @NotNull Optional<MenuSession> findSession(@NotNull UUID playerId);

    /**
     * Loads inventories of the plugin.
     */
    void loadInventories();

    /**
     * Reloads the configuration of an inventory.
     *
     * @param inventory The inventory that needs to be reloaded.
     */
    void reloadInventory(Menu inventory);

    /**
     * A context for actions and requirements run outside a chest view (a dialog, a Bedrock form, a command, an item):
     * it has no view, and the player's history.
     *
     * @param player       the player
     * @param menu         the menu the run belongs to, null for none
     * @param placeholders the placeholders
     * @param trigger      why it runs
     * @return the context
     */
    default @NotNull MenuContext context(@NotNull Player player, @Nullable Menu menu, @NotNull Placeholders placeholders, @NotNull MenuTrigger trigger) {
        return MenuContext.builder(player, this.getPlugin()).menu(menu).history(this.session(player).history())
                .placeholders(placeholders).trigger(trigger).build();
    }

    /**
     * A view with no window and no menu, for rendering {@link fr.maxlego08.menu.api.button.Button}s outside a chest
     * menu (dialog and Bedrock buttons) while their methods still take a view. Actions and requirements never get it:
     * they get a {@link MenuContext} without a view. It goes away with the button redesign.
     *
     * @return a new detached view
     */
    @ApiStatus.Internal
    @NotNull MenuView detachedView();

    /**
     * Registers a listener that follows the views of chest-like menus.
     *
     * @param inventoryListener the listener
     */
    void registerInventoryListener(MenuListener inventoryListener);

    /**
     * Unregisters a listener.
     *
     * @param inventoryListener the listener
     */
    void unregisterInventoryListener(MenuListener inventoryListener);

    /**
     * Returns the registered listeners.
     *
     * @return the listeners, in their registration order
     */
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
     * Gets the service resolving the {@code %zmenu_…%} placeholders of
     * {@link fr.maxlego08.menu.api.registry.Registries#PLACEHOLDER}.
     *
     * @return the placeholder service
     */
    @NotNull fr.maxlego08.menu.api.text.placeholder.PlaceholderService getPlaceholderService();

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
