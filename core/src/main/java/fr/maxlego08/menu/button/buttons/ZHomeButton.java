package fr.maxlego08.menu.button.buttons;

import fr.maxlego08.menu.api.button.type.HomeButton;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jspecify.annotations.NonNull;

/**
 * Opens the first menu of the player's history and clears the history.
 */
public class ZHomeButton extends HomeButton {

    private final MenuService inventoryManager;

    public ZHomeButton(MenuService inventoryManager) {
        this.inventoryManager = inventoryManager;
    }

    @Override
    public void onClick(@NonNull Player player, @NonNull InventoryClickEvent event, @NonNull InventoryEngine inventory, int slot, @NonNull Placeholders placeholders) {
        super.onClick(player, event, inventory, slot, placeholders);
        this.inventoryManager.home(player);
    }

    @Override
    protected void serializeProperties(@NonNull ConfigurationSection section) {
        section.set("type", "home");
    }

}
