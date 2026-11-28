package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.ActionHelper;
import fr.maxlego08.menu.zcore.utils.players.ActionBar;
import org.bukkit.entity.Player;
import fr.robie.minimessageflow.Template;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class ActionBarAction extends ActionHelper {

    private final String message;
    private final boolean miniMessage;
    private final transient Template template;

    public ActionBarAction(String message, boolean miniMessage) {
        this.message = message;
        this.miniMessage = miniMessage;
        this.template = miniMessage ? compile(message) : null;
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        if (this.template != null) {
            player.sendActionBar(this.template.render(placeholders.values(), player));
        } else if (!this.miniMessage) {
            ActionBar.sendActionBar(player, this.papi(placeholders.parse(this.message), player));
        }
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "actionbar");
        map.put("message", this.message);
        if (!this.miniMessage) map.put("minimessage", false);
    }
}
