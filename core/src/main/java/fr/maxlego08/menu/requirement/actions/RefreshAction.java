package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.SlotRef;
import fr.maxlego08.menu.api.text.Placeholders;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class RefreshAction extends Action {

    @Override
    protected void execute(@NotNull MenuContext context) {
        Button button = context.button();
        MenuView inventory = context.view().orElse(null);
        Placeholders placeholders = context.placeholders();
        if (button != null && inventory != null) {
            inventory.cancel(SlotRef.of(button.isPlayerInventory(), button.getRealSlot(inventory.getInventory().getSize(), inventory.getPage())));
            inventory.buildButton(button.getMasterParentButton(), placeholders);
        }
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "refresh");
    }
}
