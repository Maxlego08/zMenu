package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.menu.Menu;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.io.File;

/**
 * Called after a menu has been loaded from its file.
 */
public class InventoryLoadEvent extends MenuEvent {

    private final Plugin plugin;
    private final File file;
    private final Menu inventory;

    /**
     * Creates the event.
     *
     * @param plugin    the plugin that owns the menu
     * @param file      the file the menu was loaded from
     * @param inventory the loaded menu
     */
    public InventoryLoadEvent(@NotNull Plugin plugin,@NotNull File file,@NotNull Menu inventory) {
        this.plugin = plugin;
        this.file = file;
        this.inventory = inventory;
    }

    /**
     * Returns the plugin that owns the menu.
     *
     * @return the plugin
     */
    @Contract(pure = true)
    @NotNull
    public Plugin getPlugin() {
        return this.plugin;
    }

    /**
     * Returns the file the menu was loaded from.
     *
     * @return the file
     */
    @Contract(pure = true)
    public File getFile() {
        return this.file;
    }

    /**
     * Returns the loaded menu.
     *
     * @return the menu
     */
    @Contract(pure = true)
    @NotNull
    public Menu getInventory() {
        return this.inventory;
    }
}
