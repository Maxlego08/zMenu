package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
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

public class DialogAction extends ActionHelper {
    private final DialogService dialogManager;
    private final TextTemplate dialog;
    private final String plugin;
    private final InventoryArgument inventoryArgument;
    private final OpenDataTemplate data;

    public DialogAction(DialogService dialogManager, CommandManager commandManager, String dialog, String plugin, List<String> arguments) {
        this(dialogManager, commandManager, dialog, plugin, arguments, OpenDataTemplate.of(null));
    }

    public DialogAction(DialogService dialogManager, CommandManager commandManager, String dialog, String plugin, List<String> arguments, OpenDataTemplate data) {
        this.dialogManager = dialogManager;
        this.dialog = TextService.text(dialog);
        this.plugin = plugin;
        this.inventoryArgument = new InventoryArgument(commandManager, arguments);
        this.data = data;
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        context.plugin().getScheduler().runAtEntity(player, w -> {

            String fromName = context.menu() == null ? "" : context.menu().getFileName();

            String dialogName = TextService.render(this.dialog, placeholders, player);
            Optional<DialogInventory> optional = this.plugin == null ? this.dialogManager.getDialog(dialogName) : this.dialogManager.getDialog(this.plugin, dialogName);
            if (optional.isPresent()) {

                this.inventoryArgument.process(player,placeholders);
                MenuHistory history = context.plugin().getInventoryManager().session(player).historyForNextMenu();
                this.dialogManager.open(MenuOpenRequest.builder(player, optional.get()).history(history).data(this.data.render(placeholders, player)).build());
            } else {
                MessageUtils.message(player, Message.INVENTORY_NOT_FOUND, Placeholders.raw("name", fromName).withRaw("toName", TextService.source(this.dialog)));
            }
        });
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "dialog");
        map.put("dialog", TextService.source(this.dialog));
        if (this.plugin != null) map.put("plugin", this.plugin);
        List<String> arguments = this.inventoryArgument.getArguments();
        if (arguments != null && !arguments.isEmpty()) map.put("arguments", arguments);
        this.data.serialize(map);
    }
}
