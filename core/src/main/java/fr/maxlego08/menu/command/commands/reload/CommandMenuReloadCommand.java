package fr.maxlego08.menu.command.commands.reload;

import fr.maxlego08.menu.api.text.Placeholders;

import com.mojang.brigadier.arguments.StringArgumentType;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.command.RegisteredCommand;
import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Optional;

public class CommandMenuReloadCommand extends SubCommand<ZMenuPlugin> {

    public CommandMenuReloadCommand(ZMenuPlugin plugin) {
        super(plugin, "command", "cmd");
        this.setPermission(Permission.ZMENU_RELOAD_COMMAND.getPermission());
        this.addOptionalArgument(Commands.argument("command", StringArgumentType.string()).suggests((ctx, builder) -> {
            plugin.getCommandManager().getCommands().stream().filter(entry -> entry.name().toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase()))
                    .forEach(entry -> builder.suggest(entry.name()));
            return builder.buildFuture();
        }));

    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        Optional<String> optionalCommand = commandDispatch.getOptionalArgument("command", String.class);
        CommandManager commandManager = this.plugin.getCommandManager();
        if (optionalCommand.isPresent()) {
            String commandName = optionalCommand.get();
            Optional<RegisteredCommand> optional = commandManager.getCommand(commandName);

            if (optional.isEmpty()) {
                MessageUtils.message(commandDispatch.getSender(), Message.INVENTORY_OPEN_ERROR_COMMAND, Placeholders.raw("name", commandName));
                return CommandResultType.SUCCESS;
            }

            RegisteredCommand command = optional.get();
            String inventory = command.definition().executes() == null ? null : command.definition().executes().inventory();
            this.plugin.getMenuViewListener().close(v -> {
                MenuView inventoryDefault = (MenuView) v;
                return !inventoryDefault.isClosed() && inventory != null && this.plugin.getInventoryManager().matches(inventoryDefault.getMenuInventory(), inventory);
            });

            Message message = commandManager.reload(command) ? Message.RELOAD_COMMAND_FILE
                    : Message.RELOAD_COMMAND_ERROR;
            MessageUtils.message(commandDispatch.getSender(), message, Placeholders.raw("name", commandName));

            return CommandResultType.SUCCESS;
        }

        this.plugin.getMenuViewListener().close();
        commandManager.loadCommands();
        MessageUtils.message(commandDispatch.getSender(), Message.RELOAD_COMMAND);

        return CommandResultType.SUCCESS;
    }
}
