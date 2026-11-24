package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.menu.Menu;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.io.File;

public class InventoryLoadEvent extends MenuEvent {

    private final Plugin plugin;
    private final File file;
    private final Menu inventory;

    public InventoryLoadEvent(@NotNull Plugin plugin,@NotNull File file,@NotNull Menu inventory) {
        this.plugin = plugin;
        this.file = file;
        this.inventory = inventory;
    }

    @Contract(pure = true)
    @NotNull
    public Plugin getPlugin() {
        return this.plugin;
    }

    @Contract(pure = true)
    public File getFile() {
        return this.file;
    }

    @Contract(pure = true)
    @NotNull
    public Menu getInventory() {
        return this.inventory;
    }
}
