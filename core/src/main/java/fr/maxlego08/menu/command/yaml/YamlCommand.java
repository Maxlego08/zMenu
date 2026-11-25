package fr.maxlego08.menu.command.yaml;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.command.Command;
import fr.maxlego08.menu.api.command.CommandArgument;
import fr.robie.paperdispatch.command.BaseCommand;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * A command of a {@code commands/*.yml} file, registered with Brigadier through paper-dispatch. Reloadable, owned by
 * the plugin of the {@link Command}.
 * <p>
 * A permission without {@code deny-message} is a Brigadier requirement (the command is hidden from players without
 * it, like the Bukkit permission it replaces); with a {@code deny-message}, the command stays visible and the message
 * is sent.
 */
public class YamlCommand extends BaseCommand<Plugin> {

    private final YamlCommandExecutor executor;

    /**
     * @param plugin  zMenu
     * @param command the command
     */
    public YamlCommand(@NotNull ZMenuPlugin plugin, @NotNull Command command) {
        super(command.plugin(), label(command.command()), labels(command.aliases()));
        this.executor = new YamlCommandExecutor(plugin, command, List.of(this.getName()), command.consoleCanUse());
        this.setReloadable(true);

        if (command.permission() != null && command.denyMessage() == null) {
            this.setPermission(command.permission());
        }

        List<CommandArgument> arguments = command.arguments();
        if (arguments != null) {
            for (int index = 0; index < arguments.size(); index++) {
                this.addOptionalArgument(YamlArgumentSuggestions.argument(arguments.get(index), index == arguments.size() - 1));
            }
        }

        if (command.subCommands() != null) {
            for (Command subCommand : command.subCommands()) {
                this.addSubCommand(new YamlSubCommand(plugin, subCommand, List.of(this.getName())));
            }
        }
    }

    static String label(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    static String[] labels(List<String> names) {
        return names == null ? new String[0] : names.stream().map(YamlCommand::label).toArray(String[]::new);
    }

    public Command getCommand() {
        return this.executor.getCommand();
    }

    public YamlCommandExecutor getExecutor() {
        return this.executor;
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<Plugin> dispatch) {
        return this.executor.execute(dispatch.getContext());
    }
}
