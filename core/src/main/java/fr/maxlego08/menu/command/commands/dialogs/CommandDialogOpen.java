package fr.maxlego08.menu.command.commands.dialogs;

import fr.maxlego08.menu.api.text.Placeholders;

import com.mojang.brigadier.arguments.BoolArgumentType;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.command.NameSuggestions;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class CommandDialogOpen extends SubCommand<ZMenuPlugin> {
    private final DialogService dialogManager;

    public CommandDialogOpen(ZMenuPlugin plugin) {
        super(plugin, "open", "o");
        this.dialogManager = plugin.getDialogManager();
        this.setPermission(Permission.ZMENU_OPEN_DIALOG.getPermission());

        this.addRequiredArgument(Commands.argument("dialog-name", new NonSpaceStringArgumentType()).suggests(((context, builder) -> {
            NameSuggestions.suggestReferences(builder, this.dialogManager.getDialogNames(), Configuration.enableInventoryPaths);
            return builder.buildFuture();
        })));
        this.addOptionalArgument("player", ArgumentTypes.player());
        this.addOptionalArgument("display-message", BoolArgumentType.bool());
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        String dialogName = commandDispatch.getArgument("dialog-name", String.class);
        if (commandDispatch.hasArgument("player") && commandDispatch.resolvePlayer("player").isEmpty()) {
            MessageUtils.message(commandDispatch.getSender(), Message.COMMAND_PLAYER_NOT_ONLINE);
            return CommandResultType.SUCCESS;
        }
        Player targetPlayer = commandDispatch.resolvePlayer("player").orElse(commandDispatch.getSenderAsPlayer());

        boolean displayMessage = commandDispatch.getArgument("display-message", Boolean.class, true);

        if (targetPlayer == null) {
            MessageUtils.message(commandDispatch.getSender(), commandDispatch.getSender() instanceof ConsoleCommandSender ? Message.DIALOG_OPEN_ERROR_CONSOLE : Message.INVENTORY_OPEN_ERROR_PLAYER);
            return CommandResultType.SUCCESS;
        }

        Optional<DialogInventory> optional = this.dialogManager.getDialog(dialogName);

        if (optional.isEmpty()) {
            MessageUtils.message(commandDispatch.getSender(), Message.DIALOG_OPEN_ERROR_NOT_FOUND, Placeholders.raw("name", dialogName));
            return CommandResultType.SUCCESS;
        }

        if (displayMessage) {
            if (commandDispatch.getSender() == targetPlayer) {
                MessageUtils.message(commandDispatch.getSender(), Message.DIALOG_OPEN_SUCCESS, Placeholders.raw("name", dialogName));
            } else {
                MessageUtils.message(commandDispatch.getSender(), Message.DIALOG_OPEN_SUCCESS_OTHER, Placeholders.raw("name", dialogName).withRaw("player", targetPlayer.getName()));
            }
        }

        DialogInventory dialogInventory = optional.get();
        Player target = targetPlayer;
        this.plugin.getScheduler().runAtEntity(target, task -> this.dialogManager.openDialog(target, dialogInventory));

        return CommandResultType.SUCCESS;
    }
}
