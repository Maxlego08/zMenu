package fr.maxlego08.menu.requirement.actions;

import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.menu.Menu;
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

    public DialogAction(DialogService dialogManager, CommandManager commandManager, String dialog, String plugin, List<String> arguments) {
        this.dialogManager = dialogManager;
        this.dialog = TextService.text(dialog);
        this.plugin = plugin;
        this.inventoryArgument = new InventoryArgument(commandManager, arguments);
    }

    @Override
    protected void execute(@NonNull Player player, Button button, @NonNull InventoryEngine inventory, @NonNull Placeholders placeholders) {
        inventory.getPlugin().getScheduler().runNextTick(w -> {

            Menu fromInventory = inventory.getMenuInventory();
            List<Menu> oldInventories = inventory.getOldInventories();

            String dialogName = TextService.render(this.dialog, placeholders, player);
            Optional<DialogInventory> optional = this.plugin == null ? this.dialogManager.getDialog(dialogName) : this.dialogManager.getDialog(this.plugin, dialogName);
            if (optional.isPresent()) {
                oldInventories.add(fromInventory);

                this.inventoryArgument.process(player,placeholders);
                this.dialogManager.openDialog(player, optional.get(), oldInventories);
            } else {
                MessageUtils.message(inventory.getPlugin(), player, Message.INVENTORY_NOT_FOUND, "%name%", fromInventory.getFileName(), "%toName%", TextService.source(this.dialog), "%plugin%", this.plugin == null ? "zMenu" : this.plugin);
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
    }
}
