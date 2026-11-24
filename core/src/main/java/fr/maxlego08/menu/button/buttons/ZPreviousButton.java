package fr.maxlego08.menu.button.buttons;

import fr.maxlego08.menu.api.button.type.PreviousButton;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jspecify.annotations.NonNull;

public class ZPreviousButton extends PreviousButton {

    private final MenuService inventoryManager;

    public ZPreviousButton(MenuService inventoryManager) {
        super();
        this.inventoryManager = inventoryManager;
    }

    @Override
    protected void serializeProperties(@NonNull ConfigurationSection section) {
        section.set("type", "previous");
    }

    @Override
    public void onClick(@NonNull Player player, @NonNull InventoryClickEvent event, @NonNull InventoryEngine inventory, int slot, @NonNull Placeholders placeholders) {
        super.onClick(player, event, inventory, slot, placeholders);
        if (inventory.getPage() != 1) {
            Menu toInventory = inventory.getMenuInventory();
            this.inventoryManager.openInventory(player, toInventory, event.isLeftClick() ? inventory.getPage() - 1 : 1, inventory.getOldInventories());
        }
    }

    @Override
    public boolean hasPermission() {
        return true;
    }

    @Override
    public boolean checkPermission(@NonNull Player player, @NonNull InventoryEngine inventory, @NonNull Placeholders placeholders) {
        return inventory.getPage() != 1;
    }
}
