package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.requirement.actions.PlayerCommandAction;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;

@AutoActionLoader
public class PlayerCommandLoader extends ActionLoader {

    public PlayerCommandLoader() {
        super("player_command", "player_commands", "player command", "player commands", "player-command", "player-commands");
    }

    @Override
    public Action load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        boolean inChat = accessor.getBoolean("commandInChat", accessor.getBoolean("command-in-chat", false));
        List<String> commands = accessor.getStringList("commands");
        return new PlayerCommandAction(commands, inChat);
    }
}
