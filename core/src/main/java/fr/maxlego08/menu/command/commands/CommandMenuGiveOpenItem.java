package fr.maxlego08.menu.command.commands;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.command.NameSuggestions;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.click.OpenItemIndex;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Optional;

public class CommandMenuGiveOpenItem extends SubCommand<ZMenuPlugin> {

    public CommandMenuGiveOpenItem(ZMenuPlugin plugin) {
        super(plugin, "giveopenitem", "goi");
        this.setPermission(Permission.ZMENU_GIVE_OPEN_ITEM.getPermission());

        this.addRequiredArgument(Commands.argument("inventory-name", new NonSpaceStringArgumentType()).suggests((ctx, builder) -> {
            NameSuggestions.suggestInventories(builder, plugin.getInventoryManager());
            this.openItems().menus().formNames().stream().filter(name -> name.toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase())).forEach(builder::suggest);
            return builder.buildFuture();
        }));
        this.addOptionalArgument(Commands.argument("player", ArgumentTypes.player()));
        this.addOptionalArgument(Commands.argument("amount", IntegerArgumentType.integer(1, OpenItemIndex.MAXIMUM_AMOUNT)));
        this.addOptionalArgument(Commands.argument("uses", IntegerArgumentType.integer(1)));
    }

    private OpenItemIndex openItems() {
        return this.plugin.getInventoryManager().getOpenItems();
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        String inventoryName = commandDispatch.getArgument("inventory-name", String.class);
        if (commandDispatch.hasArgument("player") && commandDispatch.resolvePlayer("player").isEmpty()) {
            MessageUtils.message(commandDispatch.getSender(), Message.COMMAND_PLAYER_NOT_ONLINE);
            return CommandResultType.SUCCESS;
        }
        Player player = commandDispatch.resolvePlayer("player").orElse(commandDispatch.getPlayer());
        if (player == null) {
            MessageUtils.message(commandDispatch.getSender(), commandDispatch.getSender() instanceof ConsoleCommandSender ? Message.INVENTORY_OPEN_ERROR_CONSOLE : Message.INVENTORY_OPEN_ERROR_PLAYER);
            return CommandResultType.SUCCESS;
        }

        Optional<Menu> optional = this.openItems().menus().find(inventoryName);

        if (optional.isEmpty()) {
            MessageUtils.message(commandDispatch.getSender(), Message.INVENTORY_OPEN_ERROR_INVENTORY, Placeholders.raw("name", inventoryName));
            return CommandResultType.SUCCESS;
        }

        Menu inventory = optional.get();
        if (inventory.openItem() == null) {
            MessageUtils.message(commandDispatch.getSender(), Message.INVENTORY_OPEN_ITEM_ERROR, Placeholders.raw("name", inventoryName));
            return CommandResultType.SUCCESS;
        }
        if (commandDispatch.hasArgument("uses") && inventory.openItem().uses() == 0) {
            MessageUtils.message(commandDispatch.getSender(), Message.INVENTORY_OPEN_ITEM_NO_USES, Placeholders.raw("name", inventoryName));
            return CommandResultType.SUCCESS;
        }

        int amount = commandDispatch.hasArgument("amount") ? commandDispatch.getArgument("amount", Integer.class) : 0;
        int uses = commandDispatch.hasArgument("uses") ? commandDispatch.getArgument("uses", Integer.class) : 0;
        this.plugin.getScheduler().runAtEntity(player, task -> this.openItems().give(player, inventory, amount, uses));
        MessageUtils.message(commandDispatch.getSender(), Message.INVENTORY_OPEN_ITEM_SUCCESS, Placeholders.raw("name", player.getName()));
        return CommandResultType.SUCCESS;
    }
}
