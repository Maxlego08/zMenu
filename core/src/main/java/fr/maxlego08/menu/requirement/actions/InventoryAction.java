package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.ActionHelper;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.zcore.utils.InventoryArgument;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InventoryAction extends ActionHelper {

    private final MenuService inventoryManager;
    private final TextTemplate inventory;
    private final String plugin;
    private final InventoryArgument inventoryArgument;
    private final OpenDataTemplate data;
    private String stringPage;
    private int intPage;

    public InventoryAction(MenuService inventoryManager, CommandManager commandManager, String inventory, String plugin, String page, List<String> arguments) {
        this(inventoryManager, commandManager, inventory, plugin, page, arguments, OpenDataTemplate.of(null));
    }

    public InventoryAction(MenuService inventoryManager, CommandManager commandManager, String inventory, String plugin, String page, List<String> arguments,
                           OpenDataTemplate data) {
        this.inventoryManager = inventoryManager;
        this.data = data;
        this.inventory = TextService.text(inventory);
        this.plugin = plugin;
        if (page.contains("%")) {
            this.stringPage = page;
        } else {
            this.intPage = this.getInt(page);
        }
        this.inventoryArgument = new InventoryArgument(commandManager, arguments);
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "inventory");
        map.put("inventory", TextService.source(this.inventory));
        if (this.plugin != null) map.put("plugin", this.plugin);
        if (this.stringPage != null) map.put("page", this.stringPage);
        else if (this.intPage != 1) map.put("page", this.intPage);
        List<String> arguments = this.inventoryArgument.getArguments();
        if (arguments != null && !arguments.isEmpty()) map.put("arguments", arguments);
        this.data.serialize(map);
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();

        context.plugin().getScheduler().runAtEntity(player, w -> {

            String fromName = context.menu() == null ? "" : context.menu().getFileName();

            String inventoryName = TextService.render(this.inventory, placeholders, player);
            Optional<Menu> optional = this.plugin == null ? this.inventoryManager.findInventory(inventoryName) : this.inventoryManager.findInventory(this.plugin + ":" + inventoryName);
            if (optional.isPresent()) {

                int page = this.stringPage == null ? this.intPage : this.getInt(this.papi(placeholders.parse(this.stringPage), player));

                this.inventoryArgument.process(player,placeholders);
                OpenData data = this.data.render(placeholders, player);
                Runnable open = () -> this.inventoryManager.open(MenuOpenRequest.builder(player, optional.get()).page(page)
                        .history(this.inventoryManager.session(player).historyForNextMenu()).data(data).build());
                context.view().ifPresentOrElse(view -> view.closeWithAnimation(open), open);

            } else {
                MessageUtils.message(player, Message.INVENTORY_NOT_FOUND, Placeholders.raw("name", fromName).withRaw("toName", TextService.source(this.inventory)));
            }
        });
    }

    private int getInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }
}
