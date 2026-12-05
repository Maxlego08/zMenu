package fr.maxlego08.menu.command.commands;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.item.custom.CustomItemService;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;


public class CommandMenuGiveItem extends SubCommand<ZMenuPlugin> {
    private final CustomItemService itemManager;

    public CommandMenuGiveItem(ZMenuPlugin plugin) {
        super(plugin, "giveitem");
        this.itemManager = plugin.getItemManager();
        this.setPermission(Permission.ZMENU_GIVE_ITEM.getPermission());
        this.addRequiredArgument(Commands.argument("item-id", new NonSpaceStringArgumentType()).suggests((context, builder) -> {
            this.itemManager.getItemIds().stream().filter(id -> id.toLowerCase().startsWith(builder.getRemainingLowerCase())).forEach(builder::suggest);
            return builder.buildFuture();
        }));
        this.addOptionalArgument("player", ArgumentTypes.player());

    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        String itemId = commandDispatch.getArgument("item-id", String.class);
        Player target = commandDispatch.hasArgument("player") ? commandDispatch.resolvePlayer("player").orElse(null) : commandDispatch.getPlayer();
        if (target == null) {
            MessageUtils.message(commandDispatch.getSender(), commandDispatch.hasArgument("player") ? Message.COMMAND_PLAYER_NOT_ONLINE : Message.INVENTORY_OPEN_ERROR_PLAYER);
            return CommandResultType.FAILURE;
        }

        if (!this.itemManager.isCustomItem(itemId)) {
            MessageUtils.message(commandDispatch.getSender(), Message.GIVE_ITEM_NOT_FOUND, Placeholders.raw("itemId", itemId));
            return CommandResultType.FAILURE;
        }

        this.plugin.getScheduler().runAtEntity(target, task -> this.itemManager.giveItem(target, itemId));
        if (target.equals(commandDispatch.getPlayer())) {
            MessageUtils.message(commandDispatch.getSender(), Message.GIVE_ITEM_SUCCESS_SELF, Placeholders.raw("itemId", itemId));
        } else {
            MessageUtils.message(commandDispatch.getSender(), Message.GIVE_ITEM_SUCCESS_OTHER, Placeholders.raw("itemId", itemId).withRaw("player", target.getName()));
        }
        return CommandResultType.SUCCESS;
    }
}
