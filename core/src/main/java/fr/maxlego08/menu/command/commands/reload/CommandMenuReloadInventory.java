package fr.maxlego08.menu.command.commands.reload;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.command.NameSuggestions;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class CommandMenuReloadInventory extends SubCommand<ZMenuPlugin> {

    public CommandMenuReloadInventory(ZMenuPlugin plugin) {
        super(plugin, "inventory", "inv");
        this.setPermission(Permission.ZMENU_RELOAD_INVENTORY.getPermission());

        this.addOptionalArgument(Commands.argument("menu", new NonSpaceStringArgumentType()).suggests((ctx, builder) -> {
            NameSuggestions.suggestInventories(builder, plugin.getInventoryManager());
            return builder.buildFuture();
        }));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        Optional<String> optionalArgument = commandDispatch.getOptionalArgument("menu", String.class);
        MenuService inventoryManager = this.plugin.getInventoryManager();

        if (optionalArgument.isPresent()) {
            String inventoryName = optionalArgument.get();
            Optional<Menu> optional = inventoryManager.findInventory(inventoryName);

            if (optional.isEmpty()) {
                MessageUtils.message(commandDispatch.getSender(), Message.INVENTORY_OPEN_ERROR_INVENTORY, Placeholders.raw("name", inventoryName));
                return CommandResultType.SUCCESS;
            }

            Menu inventory = optional.get();
            this.plugin.getMenuViewListener().close(v -> {
                MenuView inventoryDefault = (MenuView) v;
                return !inventoryDefault.isClosed() && inventoryDefault.getMenuInventory().equals(inventory);
            });
            inventoryManager.reloadInventory(inventory);
            MessageUtils.message(commandDispatch.getSender(), Message.RELOAD_INVENTORY_FILE, Placeholders.raw("name", inventoryName));

            return CommandResultType.SUCCESS;
        }

        this.plugin.getMenuViewListener().close();
        inventoryManager.loadInventories();
        this.plugin.getInventoryManager().getOpenItems().reportCustomItems();
        MessageUtils.message(commandDispatch.getSender(), Message.RELOAD_INVENTORY, new Placeholders().withNumber("inventories", inventoryManager.getInventories(this.plugin).size()));
        return CommandResultType.SUCCESS;
    }
}
