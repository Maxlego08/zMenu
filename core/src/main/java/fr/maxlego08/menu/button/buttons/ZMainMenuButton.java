package fr.maxlego08.menu.button.buttons;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.button.type.HomeButton;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jspecify.annotations.NonNull;

public class ZMainMenuButton extends HomeButton {
    private final MenuService inventoryManager;

    public ZMainMenuButton(MenuService inventoryManager) {
        this.inventoryManager = inventoryManager;
    }

    @Override
    protected void serializeProperties(@NonNull ConfigurationSection section) {
        section.set("type", "mainmenu");
    }


    @Override
    public void onClick(@NonNull Player player, @NonNull InventoryClickEvent event, @NonNull MenuView inventory, int slot, @NonNull Placeholders placeholders) {
        super.onClick(player, event, inventory, slot, placeholders);
        if (Configuration.mainMenu.isBlank()) {
            player.closeInventory();
            MessageUtils.message(player, Message.INVENTORY_OPEN_ERROR_NO_MAIN_MENU);
            return;
        }
        this.inventoryManager.open(player, this.inventoryManager.findInventory(Configuration.mainMenu).map(Menu::key).orElse(ZMenuKeys.inventoryKey(Configuration.mainMenu)));
    }

    @Override
    public boolean checkPermission(@NonNull Player player, @NonNull MenuView inventory, @NonNull Placeholders placeholders) {
        return true;
    }

    @Override
    public boolean hasPermission() {
        return true;
    }
}
