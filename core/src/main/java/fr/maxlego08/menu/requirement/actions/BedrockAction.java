package fr.maxlego08.menu.requirement.actions;

import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.bedrock.inventory.BedrockInventory;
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

public class BedrockAction extends ActionHelper {
    private final BedrockService bedrockManager;
    private final TextTemplate bedrockInventory;
    private final String plugin;
    private final InventoryArgument inventoryArgument;

    public BedrockAction(BedrockService bedrockManager, CommandManager commandManager, String bedrockInventory, String plugin, List<String> arguments) {
        this.bedrockManager = bedrockManager;
        this.bedrockInventory = TextService.text(bedrockInventory);
        this.plugin = plugin;
        this.inventoryArgument = new InventoryArgument(commandManager, arguments);
    }

    @Override
    protected void execute(@NonNull Player player, Button button, @NonNull InventoryEngine inventory, @NonNull Placeholders placeholders) {
        inventory.getPlugin().getScheduler().runNextTick(w -> {

            Menu fromInventory = inventory.getMenuInventory();
            List<Menu> oldInventories = inventory.getOldInventories();

            String dialogName = TextService.render(this.bedrockInventory, placeholders, player);
            Optional<? extends BedrockInventory<?, ?, ?>> optional = this.plugin == null ? this.bedrockManager.getBedrockInventory(dialogName) : this.bedrockManager.getBedrockInventory(this.plugin, dialogName);
            if (optional.isPresent()) {
                oldInventories.add(fromInventory);

                this.inventoryArgument.process(player);
                this.bedrockManager.openBedrockInventory(player, optional.get(), oldInventories);
            } else {
                MessageUtils.message(inventory.getPlugin(), player, Message.INVENTORY_NOT_FOUND, "%name%", fromInventory.getFileName(), "%toName%", TextService.source(this.bedrockInventory), "%plugin%", this.plugin == null ? "zMenu" : this.plugin);
            }
        });
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "bedrock");
        map.put("bedrock", TextService.source(this.bedrockInventory));
        if (this.plugin != null) map.put("plugin", this.plugin);
        List<String> arguments = this.inventoryArgument.getArguments();
        if (arguments != null && !arguments.isEmpty()) map.put("arguments", arguments);
    }
}
