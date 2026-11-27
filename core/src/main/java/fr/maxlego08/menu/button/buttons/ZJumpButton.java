package fr.maxlego08.menu.button.buttons;

import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jspecify.annotations.NonNull;

/**
 * Opens one page of the menu, keeping the history.
 */
public class ZJumpButton extends ZNextButton {

    private final int page;

    public ZJumpButton(MenuService inventoryManager, int page) {
        super(inventoryManager);
        this.page = page;
    }

    @Override
    protected void serializeProperties(@NonNull ConfigurationSection section) {
        section.set("type", "jump");
        section.set("to-page", this.page);
    }

    @Override
    protected int targetPage(@NonNull InventoryClickEvent event, @NonNull InventoryEngine inventory) {
        return this.page;
    }

    @Override
    public boolean checkPermission(@NonNull Player player, @NonNull InventoryEngine inventory, @NonNull Placeholders placeholders) {
        return this.page != inventory.getPage();
    }
}
