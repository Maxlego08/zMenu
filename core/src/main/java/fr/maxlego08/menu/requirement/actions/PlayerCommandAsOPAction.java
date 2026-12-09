package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.common.utils.ActionHelper;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;

public class PlayerCommandAsOPAction extends ActionHelper {

    private final List<TextTemplate> commands;

    public PlayerCommandAsOPAction(List<String> commands) {
        this.commands = TextService.texts(commands);
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        var scheduler = context.plugin().getScheduler();
        scheduler.runAtEntity(player, w -> render(this.commands, placeholders, player).forEach(command -> Configuration.opGrantMethod.execute(player, context.plugin(), () -> Bukkit.dispatchCommand(player, command))));
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "player-command-as-op");
        map.put("commands", TextService.sources(this.commands));
    }
}
