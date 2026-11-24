package fr.maxlego08.menu.api.menu;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.config.SectionSerializable;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.menu.engine.InventoryResult;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.requirement.ConditionalName;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TextTemplate;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * The `Inventory` interface defines the structure and behavior of inventory-related operations.
 * <br>
 * Documentation: <a href="https://docs.zmenu.dev/api/create-inventory">Inventory documentation</a>
 * <p>This class encapsulates information about an inventory, including its size, buttons, patterns, and associated requirements.</p>
 */
public interface Menu extends Keyed, SectionSerializable {

    /**
     * Returns the key of the inventory: the name of its plugin and its file name, lowercased, with
     * every character a key cannot hold replaced by "_". With {@code enable-inventory-paths}, an
     * inventory of zMenu in a sub folder of the inventories folder has its path there instead of
     * its file name, such as {@code zmenu:admin/shop}.
     *
     * @return the key
     * @see ZMenuKeys#fileKey(String, String)
     * @see ZMenuKeys#inventoryPathKey(String)
     */
    @Override
    default @NotNull Key key() {
        return ZMenuKeys.fileKey(this.getPlugin().getName(), this.getFileName());
    }

    /**
     * Returns the name of the inventory.
     *
     * @return The name of the inventory. This name is used internally by zMenu and can be used to identify the inventory.
     */
    String getName();

    /**
     * Returns the translated name of the inventory.
     *
     * @return The name of the inventory, translated to the player's language.
     */
    String getName(@NotNull Player player, InventoryEngine InventoryEngine, Placeholders placeholders);

    /**
     * The name shown to a player ({@link #getName(Player, InventoryEngine, Placeholders)}), compiled: rendered with the
     * menu's values for the player, font images already applied by the text engine. By default the name is compiled at
     * each call; zMenu's inventories compile each of their names once.
     *
     * @param player          the player
     * @param inventoryEngine the inventory being opened
     * @param placeholders    the menu's values, for a conditional name's requirements
     * @return the name, compiled
     */
    default @NotNull Template getNameTemplate(@NotNull Player player, InventoryEngine inventoryEngine, Placeholders placeholders) {
        return TextService.get().flow().compile(this.getName(player, inventoryEngine, placeholders));
    }

    /**
     * Returns the name of the file associated with the inventory.
     *
     * <p>Use it to display or store the inventory, not to identify it: the case is kept, so it can
     * differ from {@link #key()}. Compare and look up inventories with {@link #key()}.</p>
     *
     * @return The file name. This name is the name of the configuration file.
     */
    String getFileName();

    /**
     * Returns a collection of buttons present in the inventory.
     *
     * @return A collection of buttons. This collection contains all the buttons present in the inventory, including the ones in the patterns.
     */
    Collection<Button> getButtons();

    /**
     * Returns a collection of patterns associated with the inventory.
     *
     * @return A collection of patterns. This collection contains all the patterns associated with the inventory.
     */
    Collection<Pattern> getPatterns();

    /**
     * Returns a list of buttons of a specific type.
     *
     * @param type The class type of the button.
     * @param <T>  The button type.
     * @return A list of buttons with the specified type.
     */
    <T extends Button> List<T> getButtons(Class<T> type);

    /**
     * Returns the plugin from which the inventory originates.
     *
     * @return The plugin.
     */
    Plugin getPlugin();

    /**
     * Returns the maximum number of pages for the inventory.
     *
     * @param patterns Pattern list
     * @param player   The player for whom the page count is determined.
     * @param objects  Additional elements.
     * @return The maximum number of pages.
     */
    int getMaxPage(Collection<Pattern> patterns, Player player, Object... objects);

    /**
     * Sorts the buttons based on the current page and additional elements.
     *
     * @param page    The current page.
     * @param objects Additional elements.
     * @return A list of sorted buttons.
     */
    List<Button> sortButtons(int page, Object... objects);

    /**
     * Sorts the pattern buttons based on the current page and additional elements.
     *
     * @param pattern The pattern
     * @param page    The current page.
     * @param objects Additional elements.
     * @return A list of sorted buttons.
     */
    List<Button> sortPatterns(Pattern pattern, int page, Object... objects);

    /**
     * Opens the inventory for a player and returns the result of the operation.
     *
     * @param player          The player opening the inventory.
     * @param InventoryEngine The inventory to be opened.
     * @return The result of the inventory opening.
     */
    InventoryResult openInventory(Player player, InventoryEngine InventoryEngine);

    /**
     * Performs post-opening actions for the inventory.
     *
     * @param player          The player for whom post-opening actions are performed.
     * @param InventoryEngine The default inventory object.
     */
    void postOpenInventory(Player player, InventoryEngine InventoryEngine);

    /**
     * Closes the inventory for a player.
     *
     * @param player          The player closing the inventory.
     * @param InventoryEngine The inventory to be closed.
     */
    void closeInventory(Player player, InventoryEngine InventoryEngine);

    /**
     * Returns the interval for updating buttons in the inventory.
     *
     * @return The update interval.
     */
    int getUpdateInterval();

    /**
     * Returns the configuration file associated with the inventory.
     *
     * @return The configuration file.
     */
    File getFile();

    /**
     * Returns the requirement for opening the inventory.
     *
     * @return The opening requirement.
     */
    Requirement getOpenRequirement();

    /**
     * Returns the item that can be used to open the inventory. (Left or rick click)
     *
     * @return The OpenWithItem
     */
    OpenWithItem getOpenWithItem();

    /**
     * Returns the translated name of the inventory.
     *
     * @return The translated name, a map of locale to translated name.
     */
    Map<String, String> getTranslatedNames();


    /**
     * Retrieves a list of all conditional names associated with this inventory.
     *
     * <p>These conditional names are used to determine whether a player can access the inventory, based on a
     * set of permissions.</p>
     *
     * @return A list of all conditional names associated with this inventory.
     */
    List<ConditionalName> getConditionalNames();

    /**
     * Returns the player name placeholder used in the inventory.
     * Placeholders are parsed by this player name.
     * @return The player name placeholder.
     */
    String getTargetPlayerNamePlaceholder();

    /**
     * The player name placeholder ({@link #getTargetPlayerNamePlaceholder()}) compiled, read as text for the player
     * opening the menu. By default compiled at each call; zMenu's inventories compile it once.
     *
     * @return the placeholder compiled, or null when there is none
     */
    default @Nullable TextTemplate getTargetPlayerNameTemplate() {
        return TextService.text(this.getTargetPlayerNamePlaceholder());
    }

    List<Action> getOpenActions();

    List<Action> getCloseActions();

    @Nullable
    InventoryReplacement getInventoryReplacement();

    void setInventoryReplacement(InventoryReplacement inventoryReplacement);

    /**
     * Writes this inventory in the format the inventory loader reads.
     *
     * @param section The section to write into, usually the root of the file.
     * @throws UnsupportedOperationException If this inventory, or something it holds, cannot be serialized.
     */
    @Override
    default void serialize(@NotNull ConfigurationSection section) {
        throw new UnsupportedOperationException(this.getClass().getName() + " cannot be serialized");
    }
}