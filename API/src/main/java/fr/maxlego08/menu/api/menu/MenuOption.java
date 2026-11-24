package fr.maxlego08.menu.api.menu;

import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

public interface MenuOption {

    /**
     * Returns the name of this option.
     * This name is used to identify the option in the configuration file.
     * The name is case-sensitive.
     *
     * @return The name of this option.
     */
    String getName();

    /**
     * Loads the given inventory from the given configuration file
     *
     * @param inventory           the inventory to load
     * @param file                the file that the configuration is loaded from
     * @param configuration       the configuration to load the inventory from
     * @param inventoryManager    the inventory manager to use for inventory operations
     * @param buttonManager       the button manager to use for button-related operations
     */
    void loadInventory(Menu inventory, File file, YamlConfiguration configuration, MenuService inventoryManager, ButtonService buttonManager);

    /**
     * Writes the keys this option reads in {@link #loadInventory}. Every registered option is asked
     * for every inventory, used or not, so the default writes nothing instead of refusing to serialize.
     *
     * @param inventory The inventory being serialized.
     * @param section   The section of the inventory.
     */
    default void serialize(Menu inventory, ConfigurationSection section) {
    }

    /**
     * Creates a registered option, with its {@code (Plugin)} constructor or its no-argument one.
     *
     * @return The option, or null if it cannot be created.
     */
    static @Nullable MenuOption create(@NotNull Plugin plugin, @NotNull Class<? extends MenuOption> optionClass) {
        try {
            return optionClass.getConstructor(Plugin.class).newInstance(plugin);
        } catch (NoSuchMethodException ignored) {
            try {
                return optionClass.getConstructor().newInstance();
            } catch (ReflectiveOperationException exception) {
                return null;
            }
        } catch (Exception exception) {
            return null;
        }
    }

}
