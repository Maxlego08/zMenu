package fr.maxlego08.menu.requirement.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class RefreshAction extends Action {

    @Override
    protected void execute(@NonNull Player player, Button button, @NonNull InventoryEngine inventory, @NonNull Placeholders placeholders) {
        if (button != null) {
            inventory.buildButton(button.getMasterParentButton(), placeholders);
            inventory.cancel(button.getSlot());
        }
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "refresh");
    }
}
