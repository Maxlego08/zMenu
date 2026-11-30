package fr.maxlego08.menu.command.commands.inventory;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.menu.saved.ClearedInventory;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.players.inventory.ZClearedInventoryService;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.Instant;

/**
 * {@code /zm inventory inspect <player>}: the emptied inventory, the pending items, the unreadable items and the records
 * kept aside of an online player.
 */
public class CommandMenuInventoryInspect extends SubCommand<ZMenuPlugin> {

    public CommandMenuInventoryInspect(ZMenuPlugin plugin) {
        super(plugin, "inspect");
        this.setPermission(Permission.ZMENU_INVENTORY_INSPECT.getPermission());
        this.addRequiredArgument(Commands.argument("player", ArgumentTypes.player()));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        CommandSender sender = commandDispatch.getSender();
        Player target = commandDispatch.resolvePlayer("player").orElse(null);
        if (target == null) return CommandResultType.FAILURE;

        ZClearedInventoryService service = (ZClearedInventoryService) this.plugin.getClearedInventoryService();
        ZClearedInventoryService.Inspection inspection = service.inspect(target);

        MessageUtils.message(this.plugin, sender, Message.INVENTORY_INSPECT_HEADER, "%player%", target.getName());
        if (inspection.emptied().isPresent()) {
            ClearedInventory emptied = inspection.emptied().get();
            long age = Duration.between(emptied.time(), Instant.now()).toMinutes();
            MessageUtils.message(this.plugin, sender, Message.INVENTORY_INSPECT_EMPTIED, "%mode%", emptied.mode().asString(), "%server%", emptied.server(),
                    "%age%", age, "%slots%", emptied.slots().size(), "%stash%", emptied.stashed());
        } else {
            MessageUtils.message(this.plugin, sender, Message.INVENTORY_INSPECT_NOT_EMPTIED);
        }
        MessageUtils.message(this.plugin, sender, Message.INVENTORY_INSPECT_PENDING, "%amount%", inspection.pending());
        MessageUtils.message(this.plugin, sender, Message.INVENTORY_INSPECT_QUARANTINED, "%amount%", inspection.quarantined());
        inspection.setAside().forEach((key, amount) -> {
            if (amount < 0) MessageUtils.message(this.plugin, sender, Message.INVENTORY_INSPECT_SET_ASIDE_UNREADABLE, "%key%", key);
            else MessageUtils.message(this.plugin, sender, Message.INVENTORY_INSPECT_SET_ASIDE, "%key%", key, "%amount%", amount);
        });
        return CommandResultType.SUCCESS;
    }
}
