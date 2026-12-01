package fr.maxlego08.menu.command.commands;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.configuration.Feature;
import fr.maxlego08.menu.command.commands.bedrock.CommandBedrock;
import fr.maxlego08.menu.command.commands.convert.CommandMenuConvert;
import fr.maxlego08.menu.command.commands.dialogs.CommandDialog;
import fr.maxlego08.menu.command.commands.settings.CommandMenuSettings;
import fr.maxlego08.menu.command.commands.players.CommandMenuPlayers;
import fr.maxlego08.menu.command.commands.inventory.CommandMenuInventory;
import fr.maxlego08.menu.command.commands.storage.CommandMenuStorage;
import fr.maxlego08.menu.command.commands.variables.CommandMenuVariables;
import fr.maxlego08.menu.command.commands.reload.CommandMenuReload;
import fr.maxlego08.menu.command.commands.website.CommandMenuWebsite;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.robie.paperdispatch.command.BaseCommand;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

public class CommandMenu extends BaseCommand<ZMenuPlugin> {

    public CommandMenu(ZMenuPlugin plugin) {
        super(plugin, "zmenu", "zm");
        this.setPermission(Permission.ZMENU_USE.getPermission());
        this.addSubCommand(new CommandMenuOpen(plugin));
        this.addSubCommand(new CommandMenuList(plugin));
        this.addSubCommand(new CommandMenuCreate(plugin));
        this.addSubCommand(new CommandMenuReload(plugin));
        this.addSubCommand(new CommandMenuVersion(plugin));
        this.addSubCommand(new CommandMenuPlayers(plugin));
        this.addSubCommand(new CommandMenuVariables(plugin));
        this.addSubCommand(new CommandMenuStorage(plugin));
        this.addSubCommand(new CommandMenuInventory(plugin));
        this.addSubCommand(new CommandMenuOpenMainMenu(plugin));
        this.addSubCommand(new CommandMenuTestDupe(plugin));
        this.addSubCommand(new CommandMenuSave(plugin));
        this.addSubCommand(new CommandMenuGiveOpenItem(plugin));
        this.addSubCommand(new CommandMenuEditor(plugin));
        this.addSubCommand(new CommandMenuDocumentation(plugin));
        this.addSubCommand(new CommandAddons(plugin));
        this.addSubCommand(new CommandDumplog(plugin));
        this.addSubCommand(new CommandContributors(plugin));
        if (plugin.isFeatureEnabled(Feature.CUSTOM_ITEMS)) {
            this.addSubCommand(new CommandMenuGiveItem(plugin));
        }
        this.addSubCommand(new CommandMenuAnimationReset(plugin));
        this.addSubCommand(new CommandMenuWebsite(plugin));
        this.addSubCommand(new CommandMenuConvert(plugin));
        this.addSubCommand(new CommandMenuSettings(plugin));

        if (plugin.getDialogManager() != null) {
            this.addSubCommand(new CommandDialog(plugin));
        }

        if (plugin.getBedrockManager() != null) {
            this.addSubCommand(new CommandBedrock(plugin));
        }
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        CommandSender sender = commandDispatch.getSender();
        MessageUtils.messageWO(commandDispatch.getPlugin(), sender, "<white>Inventory Builder/Marketplace§8: <click:open_url:'https://minecraft-inventory-builder.com/'><green>https://minecraft-inventory-builder.com/</click>");
        MessageUtils.messageWO(commandDispatch.getPlugin(), sender, "Get <yellow>23.5%</yellow> off at MineStrator with: <gray><click:open_url:'https://cashback.groupez.dev/'>https://cashback.groupez.dev/</click></gray>");
        return CommandResultType.SUCCESS;
    }
}
