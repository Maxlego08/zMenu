package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class CloseAction extends Action {

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        context.view().ifPresentOrElse(view -> view.closeWithAnimation(player::closeInventory), player::closeInventory);
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "close");
    }
}
