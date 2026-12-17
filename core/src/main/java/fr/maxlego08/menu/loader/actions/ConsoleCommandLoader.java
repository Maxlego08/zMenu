package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.requirement.actions.ConsoleCommandAction;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;

@AutoActionLoader
public class ConsoleCommandLoader extends ActionLoader {

    public ConsoleCommandLoader() {
        super("console_command", "console_commands", "console commands", "console command", "command", "commands", "console-commands", "console-command");
    }

    @Override
    public Action load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        List<String> commands = accessor.getStringList("commands");
        boolean stopOnFailure = accessor.getBoolean("stop-on-failure", accessor.getBoolean("stop_on_failure", false));
        return new ConsoleCommandAction(commands, stopOnFailure);
    }
}
