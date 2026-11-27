package fr.maxlego08.menu.requirement.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.Map;

/**
 * Opens the previous menu of the player's history, from a chest menu, a dialog or a Bedrock form.
 */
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
        if (this.inventoryManager.session(player).history().isEmpty()) return;
        inventory.closeWithAnimation(() -> this.inventoryManager.back(player));
    }

}
