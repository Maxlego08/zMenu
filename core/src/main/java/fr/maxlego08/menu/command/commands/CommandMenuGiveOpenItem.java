package fr.maxlego08.menu.command.commands;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.command.NameSuggestions;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class CommandMenuGiveOpenItem extends SubCommand<ZMenuPlugin> {
    private final MenuService inventoryManager;

    public CommandMenuGiveOpenItem(ZMenuPlugin plugin) {
        super(plugin, "giveopenitem", "goi");
        this.inventoryManager = plugin.getInventoryManager();
        this.setPermission(Permission.ZMENU_GIVE_OPEN_ITEM.getPermission());

        this.addRequiredArgument(Commands.argument("inventory-name", new NonSpaceStringArgumentType()).suggests((ctx, builder) -> {
            NameSuggestions.suggestInventories(builder, plugin.getInventoryManager());
            return builder.buildFuture();
        }));
        this.addOptionalArgument(Commands.argument("player", ArgumentTypes.player()));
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

        MenuService inventoryManager = commandDispatch.getPlugin().getInventoryManager();
        Optional<Menu> optional = this.inventoryManager.findInventory(inventoryName);

        if (optional.isEmpty()) {
            MessageUtils.message(commandDispatch.getSender(), Message.INVENTORY_OPEN_ERROR_INVENTORY, Placeholders.raw("name", inventoryName));
            return CommandResultType.SUCCESS;
        }

        if (!(optional.get() instanceof ContainerMenu inventory) || inventory.getOpenWithItem() == null) {
            MessageUtils.message(commandDispatch.getSender(), Message.INVENTORY_OPEN_ITEM_ERROR, Placeholders.raw("name", inventoryName));
            return CommandResultType.SUCCESS;
        } else {
            Player target = player;
            this.plugin.getScheduler().runAtEntity(target, task -> {
                ItemStack itemStack = this.plugin.getInventoryManager().getOpenItems().create(target, inventory);
                if (itemStack != null) ZUtils.give(target, itemStack);
            });
            MessageUtils.message(commandDispatch.getSender(), Message.INVENTORY_OPEN_ITEM_SUCCESS, Placeholders.raw("name", player.getName()));
        }

        return CommandResultType.SUCCESS;
    }
}
