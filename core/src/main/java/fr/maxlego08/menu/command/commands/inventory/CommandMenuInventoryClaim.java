package fr.maxlego08.menu.command.commands.inventory;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.players.inventory.ZClearedInventoryService;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * {@code /zm inventory claim}: gives the sender the items kept for them because their inventory was full. They also come
 * back by themselves when the player joins or closes a menu.
 */
public class CommandMenuInventoryClaim extends SubCommand<ZMenuPlugin> {

    public CommandMenuInventoryClaim(ZMenuPlugin plugin) {
        super(plugin, "claim");
        this.setPermission(Permission.ZMENU_INVENTORY_CLAIM.getPermission());
        this.setPlayerOnly();
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        Player player = commandDispatch.getPlayer();
        ZClearedInventoryService service = (ZClearedInventoryService) this.plugin.getClearedInventoryService();
        ZClearedInventoryService.Restored restored = service.claim(player);
        if (restored.given() == 0 && restored.pending() == 0) {
            MessageUtils.message(player, Message.INVENTORY_CLAIM_NOTHING);
        } else {
            MessageUtils.message(player, Message.INVENTORY_CLAIM_DONE, new Placeholders().withNumber("given", restored.given()).withNumber("pending", restored.pending()));
        }
        return CommandResultType.SUCCESS;
    }
}
