package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.requirement.actions.PlayerCommandAsOPAction;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;

public class PlayerCommandAsOPLoader extends ActionLoader {

    public PlayerCommandAsOPLoader() {
        super("player_command_as_op", "player_commands_as_op", "player command as op", "player commands as op", "player-command-as-op", "player-commands-as-op");
    }

    @Override
    public Action load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        List<String> commands = accessor.getStringList("commands");
        return new PlayerCommandAsOPAction(commands);
    }
}
