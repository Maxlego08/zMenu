package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.data.ActionPlayerData;
import fr.maxlego08.menu.api.action.data.ActionPlayerDataType;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.variable.VariableScope;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class DataAction extends Action {

    private final ActionPlayerData playerData;
    private final MenuPlugin plugin;

    public DataAction(ActionPlayerData playerData, MenuPlugin plugin) {
        this.playerData = playerData;
        this.plugin = plugin;
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        this.playerData.execute(player, placeholders);
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "data");
        if (this.playerData.getType() != ActionPlayerDataType.SET) map.put("action", this.playerData.getType().name());
        map.put("key", this.playerData.getKey());
        Object value = this.playerData.getValue();
        if (!Boolean.TRUE.equals(value)) map.put("value", value);
        String seconds = this.playerData.getSeconds();
        if (!"null".equals(seconds)) map.put("seconds", seconds);
        if (this.playerData.isMathExpression()) map.put("math", true);
        if (this.playerData.getScope() != VariableScope.PLAYER) map.put("scope", this.playerData.getScope().id());
    }
}
