package fr.maxlego08.menu.listener;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoListener;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

/**
 * Allows to use the key to change item in his second hand, by default the key will be F
 */
@AutoListener
public class SwapKeyListener implements Listener {
    @EventHandler
    public void onPressKey(PlayerSwapHandItemsEvent event) {
        if (Configuration.useSwapItemOffHandKeyToOpenMainMenu && !Configuration.mainMenu.isBlank()) {
            MenuService inventoryManager = ZMenuPlugin.getInstance().getInventoryManager();
            Player player = event.getPlayer();

            if (Configuration.useSwapItemOffHandKeyToOpenMainMenuNeedsShift) {
                if (player.isSneaking()) {
                    inventoryManager.open(player, inventoryManager.findInventory(Configuration.mainMenu).map(Menu::key).orElse(ZMenuKeys.inventoryKey(Configuration.mainMenu)));
                    event.setCancelled(true);
                }
            } else {
                inventoryManager.open(player, inventoryManager.findInventory(Configuration.mainMenu).map(Menu::key).orElse(ZMenuKeys.inventoryKey(Configuration.mainMenu)));
                event.setCancelled(true);
            }
        }
    }
}
