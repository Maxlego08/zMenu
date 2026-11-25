package fr.maxlego08.menu.command.yaml;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.command.Command;
import fr.maxlego08.menu.api.command.CommandArgument;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * A {@code sub-commands} entry of a YAML command. Its permission is checked when it runs, with zMenu's message (or its
 * {@code deny-message}), and the console can always use it, as before.
 */
public class YamlSubCommand extends SubCommand<Plugin> {

    private final YamlCommandExecutor executor;

    /**
     * @param plugin      zMenu
     * @param command     the sub-command
     * @param parentLabels the literals of the commands above it, from the root
     */
    public YamlSubCommand(@NotNull ZMenuPlugin plugin, @NotNull Command command, @NotNull List<String> parentLabels) {
        super(command.plugin(), YamlCommand.label(command.command()), YamlCommand.labels(command.aliases()));
        List<String> labels = new ArrayList<>(parentLabels);
        labels.add(this.getName());
        this.executor = new YamlCommandExecutor(plugin, command, List.copyOf(labels), true);

        List<CommandArgument> arguments = command.arguments();
        if (arguments != null) {
            for (int index = 0; index < arguments.size(); index++) {
                this.addOptionalArgument(YamlArgumentSuggestions.argument(arguments.get(index), index == arguments.size() - 1));
            }
        }

        if (command.subCommands() != null) {
            for (Command subCommand : command.subCommands()) {
                this.addSubCommand(new YamlSubCommand(plugin, subCommand, labels));
            }
        }
    }

    public YamlCommandExecutor getExecutor() {
        return this.executor;
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<Plugin> dispatch) {
        return this.executor.execute(dispatch.getContext());
    }
}
