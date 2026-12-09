package fr.maxlego08.menu.command.commands.inventory;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.common.enums.Permission;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.jetbrains.annotations.NotNull;

/**
 * {@code /zm inventory <inspect|restore|claim>}: what zMenu keeps for a player whose inventory a menu emptied.
 */
public class CommandMenuInventory extends SubCommand<ZMenuPlugin> {

    public CommandMenuInventory(ZMenuPlugin plugin) {
        super(plugin, "inventory");
        this.setPermission(Permission.ZMENU_INVENTORY.getPermission());
        this.addSubCommand(new CommandMenuInventoryInspect(plugin));
        this.addSubCommand(new CommandMenuInventoryRestore(plugin));
        this.addSubCommand(new CommandMenuInventoryClaim(plugin));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        return CommandResultType.SUCCESS;
    }
}
