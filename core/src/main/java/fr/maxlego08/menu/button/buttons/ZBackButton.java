package fr.maxlego08.menu.button.buttons;

import fr.maxlego08.menu.api.button.type.BackButton;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jspecify.annotations.NonNull;

import java.util.List;

// ToDo, vérifier le bon fonctionnement de cette class parce que je suis pas sur que c'est une bonne idée de stocker la variable pour tout le monde

public class ZBackButton extends BackButton {

    protected final MenuService inventoryManager;
    protected Menu inventory;

    public ZBackButton(MenuService inventoryManager) {
        super();
        this.inventoryManager = inventoryManager;
    }

    @Override
    public void onClick(@NonNull Player player, @NonNull InventoryClickEvent event, @NonNull InventoryEngine inventory, int slot, @NonNull Placeholders placeholders) {
        super.onClick(player, event, inventory, slot, placeholders);

        if (this.inventory == null) {
            return;
        }

        List<Menu> oldInventories = inventory.getOldInventories();
        oldInventories.remove(this.inventory);
        Menu toInventory = this.inventory;

        inventory.getButtons().forEach(button -> button.onBackClick(player, event, inventory, oldInventories, toInventory, slot));

        this.inventoryManager.openInventory(player, toInventory, 1, oldInventories);
    }

    @Override
    public void onInventoryOpen(@NonNull Player player, @NonNull InventoryEngine inventory, @NonNull Placeholders placeholders) {

        List<Menu> oldInventories = inventory.getOldInventories();
        if (!oldInventories.isEmpty()) {
            this.inventory = oldInventories.getLast();
        }
    }

    @Override
    protected void serializeProperties(@NonNull ConfigurationSection section) {
        section.set("type", "back");
    }

}
