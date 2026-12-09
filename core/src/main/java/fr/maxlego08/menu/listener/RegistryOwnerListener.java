package fr.maxlego08.menu.listener;

import fr.maxlego08.menu.ZItemManager;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoListener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;

/**
 * Removes what a plugin left in zMenu when it disables: its entries in the open registries, the registries it created,
 * its registry and menu listeners, mechanic listeners, commands and menus. It can then register again if it is enabled
 * once more, and zMenu keeps no reference to its classes.
 */
@AutoListener
public class RegistryOwnerListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPluginDisable(PluginDisableEvent event) {
        ZMenuPlugin plugin = ZMenuPlugin.getInstance();
        Plugin addon = event.getPlugin();
        if (addon == plugin) return;
        ClassLoader loader = addon.getClass().getClassLoader();

        plugin.getInventoryManager().getRegistries().unregisterOwner(addon.getName(), loader);
        plugin.getInventoryManager().unregisterInventoryListeners(loader);
        plugin.getInventoryManager().deleteInventories(addon);
        if (plugin.getDialogManager() != null) plugin.getDialogManager().deleteDialog(addon);
        if (plugin.getBedrockManager() != null) plugin.getBedrockManager().deleteBedrockInventory(addon);
        if (plugin.getItemManager() instanceof ZItemManager itemManager) itemManager.unregisterListeners(addon);
        if (plugin.getCommandManager() != null) plugin.getCommandManager().unregisterCommands(addon);
    }
}
