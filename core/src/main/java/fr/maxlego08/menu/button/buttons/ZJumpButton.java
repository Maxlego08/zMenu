package fr.maxlego08.menu.button.buttons;

import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;

public class ZJumpButton extends ZNextButton {
    private final int page;
    private final MenuService inventoryManager;

    public ZJumpButton(MenuService inventoryManager, int page) {
        super(inventoryManager);
        this.inventoryManager = inventoryManager;
        this.page = page;
    }

    @Override
    protected void serializeProperties(@NonNull ConfigurationSection section) {
        section.set("type", "jump");
        section.set("to-page", this.page);
    }

    @Override
    public void onClick(@NonNull Player player, @NonNull InventoryClickEvent event, @NonNull InventoryEngine inventory, int slot, @NonNull Placeholders placeholders) {
        super.onClick(player, event, inventory, slot, placeholders);

        Menu toInventory = inventory.getMenuInventory();
        this.inventoryManager.openInventory(player, toInventory, this.page, new ArrayList<>());
    }

    @Override
    public boolean checkPermission(@NonNull Player player, @NonNull InventoryEngine inventory, @NonNull Placeholders placeholders) {
        return this.page != inventory.getPage();
    }
}
