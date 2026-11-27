package fr.maxlego08.menu.api.menu;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.config.SectionSerializable;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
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
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What every menu has, whatever shows it: a chest-like inventory ({@link fr.maxlego08.menu.api.menu.type.ContainerMenu}),
 * a dialog or a Bedrock form.
 * <br>
 * Documentation: <a href="https://docs.zmenu.dev/api/create-inventory">Inventory documentation</a>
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
    String getName(@NotNull Player player, InventoryEngine inventoryEngine, Placeholders placeholders);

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
     * Returns the plugin from which the inventory originates.
     *
     * @return The plugin.
     */
    Plugin getPlugin();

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

    /**
     * Reads a value an addon kept on this menu.
     *
     * @param attribute the attribute
     * @param <T>       the type of the value
     * @return the value, when the menu has one
     */
    default <T> @NotNull Optional<T> attribute(@NotNull MenuAttribute<T> attribute) {
        return Optional.empty();
    }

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
