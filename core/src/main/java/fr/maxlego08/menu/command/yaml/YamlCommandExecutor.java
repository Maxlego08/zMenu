package fr.maxlego08.menu.command.yaml;

import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionResult;
import fr.maxlego08.menu.api.command.argument.CommandArgumentValue;
import fr.maxlego08.menu.api.command.node.CommandArgumentDefinition;
import fr.maxlego08.menu.api.command.node.CommandExecution;
import fr.maxlego08.menu.api.command.node.CommandFlagDefinition;
import fr.maxlego08.menu.api.command.node.CommandNodeDefinition;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.view.ContainerMenuView;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.MessageComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Runs a command node once Brigadier has parsed it: reads its arguments and flags into placeholders and player
 * arguments, checks {@code executes.requirements}, runs the actions and opens the inventory. A node without
 * {@code executes} sends its usage.
 */
public final class YamlCommandExecutor {

    private final ZMenuPlugin plugin;
    private final CommandNodeDefinition node;
    private final List<String> labels;

    public YamlCommandExecutor(@NotNull ZMenuPlugin plugin, @NotNull CommandNodeDefinition node, @NotNull List<String> labels) {
        this.plugin = plugin;
        this.node = node;
        this.labels = List.copyOf(labels);
    }

    /**
     * The usage lines of a node and its sub-commands: {@code /root sub <required> [optional] [--flag <value>]}, or the
     * node's {@code usage} when it has one.
     *
     * @param node   the node
     * @param labels the literals typed to reach it
     * @return the lines, this node first when it runs something
     */
    @NotNull
    public static List<String> usages(@NotNull CommandNodeDefinition node, @NotNull List<String> labels) {
        if (node.usage() != null) return List.of(node.usage());
        List<String> lines = new ArrayList<>();
        if (node.executes() != null) {
            StringBuilder line = new StringBuilder("/").append(String.join(" ", labels));
            for (CommandArgumentDefinition argument : node.arguments()) {
                line.append(argument.optional() ? " [" : " <").append(argument.name()).append(argument.optional() ? "]" : ">");
            }
            for (CommandFlagDefinition flag : node.flags()) {
                line.append(" [--").append(flag.name());
                if (!flag.isSwitch()) line.append(" <").append(flag.name()).append('>');
                line.append(']');
            }
            lines.add(line.toString());
        }
        for (CommandNodeDefinition child : node.subCommands()) {
            List<String> childLabels = new ArrayList<>(labels);
            childLabels.add(child.name());
            lines.addAll(usages(child, childLabels));
        }
        return lines;
    }

    @NotNull
    public CommandNodeDefinition getNode() {
        return this.node;
    }

    @NotNull
    public CommandResultType execute(@NotNull CommandDispatch<ZMenuPlugin> dispatch) {
        CommandSender sender = dispatch.getSender();
        CommandExecution executes = this.node.executes();
        if (executes == null) {
            for (String usage : usages(this.node, this.labels)) {
                MessageUtils.message(this.plugin, sender, Message.COMMAND_SYNTAX_ERROR, "%syntax%", usage);
            }
            return CommandResultType.FAILURE;
        }

        CommandContext<CommandSourceStack> context = dispatch.getContext();
        Map<String, String> values = new LinkedHashMap<>();
        Player target = sender instanceof Player player ? player : null;
        CommandArgumentDefinition lastGiven = null;
        try {
            for (CommandArgumentDefinition argument : this.node.arguments()) {
                CommandArgumentValue value = read(context, argument, argument.name());
                if (value == null) {
                    if (argument.defaultValue() != null) values.put(argument.name(), argument.defaultValue());
                    continue;
                }
                lastGiven = argument;
                if (target == null && value.value() instanceof Player player) target = player;
                values.put(argument.name(), value.text());
            }
            for (CommandFlagDefinition flag : this.node.flags()) {
                if (dispatch.hasFlag(flag.name())) {
                    values.put(flag.name(), flag.isSwitch() ? "true" : flag.type().read(context, YamlCommandFactory.FLAG_PREFIX + flag.name()).text());
                } else if (flag.defaultValue() != null) {
                    values.put(flag.name(), flag.defaultValue());
                } else if (flag.isSwitch()) {
                    values.put(flag.name(), "false");
                }
            }
        } catch (CommandSyntaxException exception) {
            sender.sendMessage(MessageComponentSerializer.message().deserialize(exception.getRawMessage()));
            return CommandResultType.FAILURE;
        }

        if (target == null) {
            MessageUtils.message(this.plugin, sender, Message.COMMAND_NO_CONSOLE);
            return CommandResultType.FAILURE;
        }

        Placeholders placeholders = new Placeholders();
        Player finalTarget = target;
        values.forEach((name, value) -> {
            placeholders.registerRaw(name, value);
            this.plugin.getCommandManager().setPlayerArgument(finalTarget, name, value);
        });

        ContainerMenuView inventoryDefault = new ContainerMenuView();
        inventoryDefault.setPlugin(this.plugin);

        CommandExecution argumentExecutes = lastGiven == null ? null : lastGiven.executes();
        boolean mainExecutes = lastGiven == null || lastGiven.mainExecutes();
        String inventory = mainExecutes ? executes.inventory() : null;
        if (argumentExecutes != null) {
            this.run(argumentExecutes, target, inventoryDefault, placeholders);
            if (argumentExecutes.inventory() != null) inventory = argumentExecutes.inventory();
        }
        if (mainExecutes) this.run(executes, target, inventoryDefault, placeholders);

        if (inventory != null) {
            Optional<Menu> menu = this.plugin.getInventoryManager().findInventory(inventory);
            if (menu.isPresent()) {
                this.plugin.getInventoryManager().open(target, menu.get());
            } else {
                Logger.info("The command /" + String.join(" ", this.labels) + " opens the inventory " + inventory + ", which does not exist.", Logger.LogType.WARNING);
            }
        }
        return CommandResultType.SUCCESS;
    }

    /**
     * Runs the requirements, each running its {@code success} or {@code deny} actions without stopping the command, then
     * the actions.
     */
    private void run(CommandExecution execution, Player target, ContainerMenuView inventoryDefault, Placeholders placeholders) {
        for (Requirement requirement : execution.requirements()) {
            requirement.execute(this.plugin.getInventoryManager().context(target, null, placeholders, MenuTrigger.COMMAND));
        }
        for (Action action : execution.actions()) {
            if (action.preExecuteChain(this.plugin.getInventoryManager().context(target, null, placeholders, MenuTrigger.COMMAND)) == ActionResult.STOP) break;
        }
    }

    private static CommandArgumentValue read(CommandContext<CommandSourceStack> context, CommandArgumentDefinition argument, String name) throws CommandSyntaxException {
        try {
            return argument.type().read(context, name);
        } catch (IllegalArgumentException missing) {
            return null;
        }
    }
}
