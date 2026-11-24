package fr.maxlego08.menu.requirement.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;

public class BackAction extends Action {

    private final MenuService inventoryManager;

    public BackAction(MenuService inventoryManager) {
        this.inventoryManager = inventoryManager;
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "back");
    }

    @Override
    protected void execute(@NonNull Player player, Button button, @NonNull InventoryEngine inventory, @NonNull Placeholders placeholders) {
        List<Menu> oldInventories = inventory.getOldInventories();

        if (!oldInventories.isEmpty()) {
            Menu currentInventory = oldInventories.getLast();
            oldInventories.remove(currentInventory);

            inventory.getButtons().forEach(btn -> btn.onBackClick(player, null, inventory, oldInventories, currentInventory, 0));
            inventory.closeWithAnimation(() -> this.inventoryManager.openInventory(player, currentInventory, 1, oldInventories));
        }
    }

}
