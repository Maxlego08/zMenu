package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.Button;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class RefreshInventoryAction extends Action {

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Button button = context.button();
        if (button != null) {
            context.plugin().getInventoryManager().reopen(player);
        }
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "refresh-inventory");
    }
}
