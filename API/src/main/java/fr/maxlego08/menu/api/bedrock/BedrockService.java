package fr.maxlego08.menu.api.bedrock;

import fr.maxlego08.menu.api.exception.DialogException;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.bedrock.inventory.BedrockInventory;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import fr.maxlego08.menu.api.menu.session.MenuHistory;

import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Loads, stores and opens the Bedrock forms (Bedrock inventories) of zMenu and its addons.
 */
public interface BedrockService {

    /**
     * Loads a Bedrock inventory from a file of a plugin's data folder, wrapping any inventory error in a
     * {@link DialogException}.
     *
     * @param plugin   the plugin owning the file
     * @param fileName the path of the file, relative to the plugin's data folder
     * @return the loaded inventory
     * @throws DialogException if the file is missing or invalid
     */
    BedrockInventory<?,?,?> loadBedrockInventory(Plugin plugin, String fileName) throws DialogException;

    /**
     * Finds a Bedrock inventory by its reference, {@code plugin:name} or {@code name}.
     *
     * @param name the reference
     * @return the inventory, or empty
     */
    Optional<BedrockInventory<?,?,?>> getBedrockInventory(String name);

    /**
     * Finds a Bedrock inventory of a plugin.
     *
     * @param pluginName the name of the plugin, case ignored
     * @param fileName   the name of the inventory
     * @return the inventory, or empty
     */
    Optional<BedrockInventory<?,?,?>> getBedrockInventory(String pluginName, String fileName);

    /**
     * Finds a Bedrock inventory of a plugin.
     *
     * @param plugin   the plugin
     * @param fileName the name of the inventory
     * @return the inventory, or empty
     */
    Optional<BedrockInventory<?,?,?>> getBedrockInventory(Plugin plugin, String fileName);

    /**
     * Removes the Bedrock inventories named by a reference, read as {@link #getBedrockInventory(String)} reads it.
     *
     * @param name the reference
     */
    void deleteBedrockInventory(String name);

    /**
     * Removes every Bedrock inventory of a plugin.
     *
     * @param plugin the plugin
     */
    void deleteBedrockInventory(Plugin plugin);

    /**
     * Loads (again) the Bedrock inventories of zMenu's {@code bedrock} folder.
     */
    void loadBedrockInventory();

    /**
     * Loads a Bedrock inventory from a file of a plugin's data folder.
     *
     * @param plugin   the plugin owning the file
     * @param fileName the path of the file, relative to the plugin's data folder
     * @return the loaded inventory, or null when it could not be registered
     * @throws DialogException    if the file does not exist
     * @throws InventoryException if the file is invalid
     */
    BedrockInventory<?,?,?> loadInventory(Plugin plugin, String fileName) throws DialogException, InventoryException;

    /**
     * Loads a Bedrock inventory from a file.
     *
     * @param plugin the plugin owning the file
     * @param file   the file
     * @return the loaded inventory, or null when it could not be registered
     * @throws DialogException    if the file cannot be read
     * @throws InventoryException if the file is invalid
     */
    BedrockInventory<?,?,?> loadInventory(Plugin plugin, File file) throws DialogException, InventoryException;

    /**
     * Loads a Bedrock inventory from a file of a plugin's data folder, as an instance of the given class.
     *
     * @param plugin      the plugin owning the file
     * @param fileName    the path of the file, relative to the plugin's data folder
     * @param dialogClass the class of the inventory to create
     * @return the loaded inventory, or null when it could not be registered
     * @throws DialogException    if the file does not exist
     * @throws InventoryException if the file is invalid
     */
    BedrockInventory<?,?,?> loadInventory(Plugin plugin, String fileName, Class<? extends BedrockInventory<?,?,?>> dialogClass) throws DialogException, InventoryException;

    /**
     * Loads a Bedrock inventory from a file, as an instance of the given class.
     *
     * @param plugin      the plugin owning the file
     * @param file        the file
     * @param dialogClass the class of the inventory to create
     * @return the loaded inventory, or null when it could not be registered
     * @throws DialogException    if the file cannot be read
     * @throws InventoryException if the file is invalid
     */
    BedrockInventory<?,?,?> loadInventory(Plugin plugin, File file, Class<? extends BedrockInventory<?,?,?>> dialogClass) throws DialogException, InventoryException;

    /**
     * Opens a Bedrock inventory for a player, with an empty history. Players who are not on Bedrock get an error
     * message instead.
     *
     * @param player           the player
     * @param bedrockInventory the inventory to open
     */
    default void openBedrockInventory(Player player, BedrockInventory<?,?,?> bedrockInventory) {
        this.open(MenuOpenRequest.of(player, bedrockInventory));
    }

    /**
     * Opens a Bedrock inventory for a player. Players who are not on Bedrock get an error message instead.
     *
     * @param player           the player
     * @param bedrockInventory the inventory to open
     * @param history          the menus opened before, used to go back
     */
    default void openBedrockInventory(Player player, BedrockInventory<?,?,?> bedrockInventory, MenuHistory history) {
        this.open(MenuOpenRequest.builder(player, bedrockInventory).history(history).build());
    }

    /**
     * Opens a Bedrock inventory, as {@link fr.maxlego08.menu.api.dialog.DialogService#open(MenuOpenRequest)} opens a
     * dialog. Its page is not used. Players who are not on Bedrock get an error message instead.
     *
     * @param request the inventory to open, and for whom
     * @return whether it was sent to the player
     * @since 1.2.0.0
     */
    @NotNull OpenResult open(@NotNull MenuOpenRequest request);

    /**
     * Returns every loaded Bedrock inventory.
     *
     * @return an unmodifiable view of the inventories
     */
    Collection<BedrockInventory<?,?,?>> getBedrockInventory();

    /**
     * Returns the references of every loaded Bedrock inventory, as lowercase {@code plugin:name}.
     *
     * @return an unmodifiable set of references
     */
    Set<String> getBedrockInventoryNames();

    /**
     * Forgets the open Bedrock inventories and loads zMenu's {@code bedrock} folder again.
     */
    void reloadBedrockInventory();

    /**
     * Tells whether a player plays on Bedrock Edition.
     *
     * @param player the player
     * @return true for a Bedrock player
     */
    boolean isBedrockPlayer(Player player);

    /**
     * Tells whether an online player plays on Bedrock Edition.
     *
     * @param playerName the exact name of the player
     * @return true for an online Bedrock player, false otherwise or when the player is offline
     */
    boolean isBedrockPlayer(String playerName);
}
