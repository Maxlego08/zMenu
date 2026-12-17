package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.menu.MenuService;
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
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        if (this.inventoryManager.session(player).history().isEmpty()) return;
        Runnable back = () -> this.inventoryManager.back(player);
        context.view().ifPresentOrElse(view -> view.closeWithAnimation(back), back);
    }

}
