package fr.maxlego08.menu.button.buttons;

import fr.maxlego08.menu.api.button.type.NextButton;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jspecify.annotations.NonNull;

/**
 * Opens the next page (left click) or the last page (other clicks) of the menu, keeping the history.
 */
public class ZNextButton extends NextButton {

    private final MenuService inventoryManager;

    public ZNextButton(MenuService inventoryManager) {
        super();
        this.inventoryManager = inventoryManager;
    }

    @Override
    protected void serializeProperties(@NonNull ConfigurationSection section) {
        section.set("type", "next");
    }

    @Override
    public void onClick(@NonNull Player player, @NonNull InventoryClickEvent event, @NonNull InventoryEngine inventory, int slot, @NonNull Placeholders placeholders) {
        super.onClick(player, event, inventory, slot, placeholders);
        int page = this.targetPage(event, inventory);
        if (page != inventory.getPage()) {
            this.inventoryManager.openPage(player, page);
        }
    }

    /**
     * @param event     the click
     * @param inventory the view
     * @return the page this button opens; the current page to do nothing
     */
    protected int targetPage(@NonNull InventoryClickEvent event, @NonNull InventoryEngine inventory) {
        if (inventory.getPage() >= inventory.getMaxPage()) return inventory.getPage();
        return event.isLeftClick() ? inventory.getPage() + 1 : inventory.getMaxPage();
    }

    @Override
    public boolean hasPermission() {
        return true;
    }

    @Override
    public boolean checkPermission(@NonNull Player player, @NonNull InventoryEngine inventory, @NonNull Placeholders placeholders) {
        return inventory.getPage() < inventory.getMaxPage();
    }

}
