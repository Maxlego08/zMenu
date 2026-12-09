package fr.maxlego08.menu.command.commands.dialogs;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.jetbrains.annotations.NotNull;

public class CommandDialogReload extends SubCommand<ZMenuPlugin> {
    public CommandDialogReload(ZMenuPlugin plugin) {
        super(plugin, "reload", "rl");
        this.setPermission(Permission.ZMENU_RELOAD_DIALOG.getPermission());

    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        DialogService dialogManager = this.plugin.getDialogManager();
        dialogManager.reloadDialogs();

        MessageUtils.message(commandDispatch.getSender(), Message.RELOAD_DIALOGS, new Placeholders().withNumber("dialogs", dialogManager.getDialogs().size()));
        return CommandResultType.SUCCESS;
    }
}
