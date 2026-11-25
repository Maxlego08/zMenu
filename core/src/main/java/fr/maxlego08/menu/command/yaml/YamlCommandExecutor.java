package fr.maxlego08.menu.command.yaml;

import com.mojang.brigadier.context.CommandContext;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionResult;
import fr.maxlego08.menu.api.command.Command;
import fr.maxlego08.menu.api.command.CommandArgument;
import fr.maxlego08.menu.api.command.CommandArgumentValidator;
import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.command.validators.MessageArgumentValidator;
import fr.maxlego08.menu.command.validators.OnlinePlayerArgumentValidator;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.inventory.inventories.InventoryDefault;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.paperdispatch.command.CommandResultType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Runs a YAML {@link Command} (or one of its sub-commands) once Brigadier has parsed it: sender and permission checks,
 * argument validation with zMenu's messages, argument storage for the menus, then the actions and the inventory.
 * <p>
 * Every argument is optional in the Brigadier tree, so that a missing required argument reaches this class and gets
 * zMenu's syntax message instead of Brigadier's generic error.
 */
public final class YamlCommandExecutor {

    private final ZMenuPlugin plugin;
    private final Command command;
    private final String syntax;
    private final boolean consoleCanUse;

    /**
     * @param plugin        the plugin
     * @param command       the command (or sub-command) to run
     * @param labels        the literals typed to reach it, from the root command to this one
     * @param consoleCanUse whether a sender that is not a player passes the console check
     */
    public YamlCommandExecutor(@NotNull ZMenuPlugin plugin, @NotNull Command command, @NotNull List<String> labels, boolean consoleCanUse) {
        this.plugin = plugin;
        this.command = command;
        this.syntax = buildSyntax(labels, command.arguments());
        this.consoleCanUse = consoleCanUse;
    }

    /**
     * Builds the syntax shown by the syntax error message: {@code /root sub <required> [<optional>]}, required arguments first.
     *
     * @param labels    the literals from the root command to this one
     * @param arguments the arguments of the command
     * @return the syntax
     */
    public static String buildSyntax(@NotNull List<String> labels, @Nullable List<CommandArgument> arguments) {
        StringBuilder builder = new StringBuilder("/").append(String.join(" ", labels));
        if (arguments != null) {
            for (CommandArgument argument : arguments) {
                if (argument.isRequired()) builder.append(" <").append(argument.getArgument()).append(">");
            }
            for (CommandArgument argument : arguments) {
                if (!argument.isRequired()) builder.append(" [<").append(argument.getArgument()).append(">]");
            }
        }
        return builder.toString();
    }

    public String getSyntax() {
        return this.syntax;
    }

    public Command getCommand() {
        return this.command;
    }

    /**
     * Runs the command for the parsed input.
     *
     * @param context the Brigadier context
     * @return the result
     */
    public CommandResultType execute(@NotNull CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();

        if (!(sender instanceof Player) && !this.consoleCanUse) {
            MessageUtils.message(this.plugin, sender, Message.COMMAND_NO_CONSOLE);
            return CommandResultType.FAILURE;
        }

        String permission = this.command.permission();
        if (permission != null && !sender.hasPermission(permission)) {
            if (this.command.denyMessage() != null) {
                MessageUtils.messageWO(this.plugin, sender, this.command.denyMessage());
            } else {
                MessageUtils.message(this.plugin, sender, Message.COMMAND_NO_PERMISSION);
            }
            return CommandResultType.FAILURE;
        }

        List<String> values = readArguments(context, this.command.arguments());
        try {
            if (this.perform(sender, values)) return CommandResultType.SUCCESS;
        } catch (Exception exception) {
            if (Configuration.enableDebug) Logger.error(exception);
        }
        MessageUtils.message(this.plugin, sender, Message.COMMAND_SYNTAX_ERROR, "%syntax%", this.syntax);
        return CommandResultType.FAILURE;
    }

    /**
     * Reads the values typed for the arguments, in order, stopping at the first one that was not typed.
     *
     * @param context   the Brigadier context
     * @param arguments the arguments of the command
     * @return the typed values
     */
    public static List<String> readArguments(@NotNull CommandContext<CommandSourceStack> context, @Nullable List<CommandArgument> arguments) {
        List<String> values = new ArrayList<>();
        if (arguments == null) return values;
        for (CommandArgument argument : arguments) {
            try {
                values.add(context.getArgument(argument.getArgument(), String.class));
            } catch (IllegalArgumentException exception) {
                break;
            }
        }
        return values;
    }

    /**
     * @return {@code false} for a syntax error; {@code true} when the command ran or already told the sender what was wrong
     */
    private boolean perform(CommandSender sender, List<String> args) {

        Optional<Menu> optional = this.findInventory(this.command.inventory());
        MenuService manager = this.plugin.getInventoryManager();
        CommandArgument lastArgument = null;
        Placeholders placeholders = new Placeholders();
        Map<String, String> playerArguments = new HashMap<>();
        Player targetPlayer = sender instanceof Player player ? player : null;

        if (this.command.hasArgument()) {

            List<CommandArgument> arguments = this.command.arguments();
            long required = arguments.stream().filter(CommandArgument::isRequired).count();
            if (args.size() < required) return false;

            for (int index = 0; index < arguments.size(); index++) {

                CommandArgument argument = arguments.get(index);
                lastArgument = argument;
                String defaultValue = argument.getDefaultValue();
                String value = index < args.size() ? args.get(index) : (defaultValue != null && !defaultValue.isEmpty() ? defaultValue : "");
                if (value.isEmpty() && argument.isRequired()) {
                    return false;
                }

                Optional<String> optionalInventory = argument.getInventory();
                if (optionalInventory.isPresent()) {
                    optional = this.findInventory(optionalInventory.get());
                }

                if (value.isEmpty() && !argument.isRequired()) {
                    lastArgument = null;
                } else {

                    Optional<CommandArgumentValidator> validatorOptional = this.plugin.getCommandManager().getArgumentValidator(argument.getType());

                    if (validatorOptional.isPresent()) {
                        CommandArgumentValidator validator = validatorOptional.get();
                        if (targetPlayer == null && validator instanceof OnlinePlayerArgumentValidator) {
                            targetPlayer = this.plugin.getServer().getPlayerExact(value);
                        }

                        if (!validator.isValid(value)) {
                            if (validator instanceof MessageArgumentValidator messageValidator) {
                                MessageUtils.message(this.plugin, sender, messageValidator.getMessage(), "%argument%", argument.getArgument());
                            } else {
                                MessageUtils.message(this.plugin, sender, validator.getErrorMessage(), "%argument%", argument.getArgument());
                            }
                            return true;
                        }
                    }

                    placeholders.registerRaw(argument.getArgument(), value);
                    playerArguments.put(argument.getArgument(), value);
                }
            }
        }

        if (targetPlayer == null) {
            MessageUtils.message(this.plugin, sender, Message.COMMAND_NO_CONSOLE);
            return true;
        }
        Player finalTargetPlayer = targetPlayer;

        if (!playerArguments.isEmpty()) {
            CommandManager commandManager = this.plugin.getCommandManager();
            playerArguments.forEach((argument, value) -> commandManager.setPlayerArgument(finalTargetPlayer, argument, value));
        }

        boolean performMainActions = lastArgument == null || lastArgument.isPerformMainActions();

        InventoryDefault inventoryDefault = new InventoryDefault();
        inventoryDefault.setPlugin(this.plugin);

        if (lastArgument != null) {
            for (Action action : lastArgument.getActions()) {
                if (action.preExecuteChain(finalTargetPlayer, null, inventoryDefault, placeholders) == ActionResult.STOP) {
                    break;
                }
            }
        }

        if (performMainActions) {
            this.command.actions_requirements().forEach(requirement -> requirement.execute(finalTargetPlayer, null, inventoryDefault, placeholders));
            for (Action action : this.command.actions()) {
                if (action.preExecuteChain(finalTargetPlayer, null, inventoryDefault, placeholders) == ActionResult.STOP) {
                    break;
                }
            }
            optional.ifPresent(inventory -> manager.openInventory(finalTargetPlayer, inventory));
        }

        return true;
    }

    private Optional<Menu> findInventory(@Nullable String inventoryName) {
        if (inventoryName == null) return Optional.empty();
        return this.plugin.getInventoryManager().findInventory(inventoryName);
    }
}
