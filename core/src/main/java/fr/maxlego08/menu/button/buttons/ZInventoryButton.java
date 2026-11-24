package fr.maxlego08.menu.button.buttons;

import fr.maxlego08.menu.api.button.type.InventoryButton;
import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.zcore.utils.InventoryArgument;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Optional;

public class ZInventoryButton extends InventoryButton {

    private final MenuService inventoryManager;
    private final String inventoryName;
    private final String pluginName;
    private final InventoryArgument inventoryArgument;
    private final int toPage;

    public ZInventoryButton(MenuService inventoryManager, CommandManager commandManager, String inventoryName, String pluginName, List<String> arguments, int toPage) {
        super();
        this.inventoryManager = inventoryManager;
        this.inventoryName = inventoryName;
        this.pluginName = pluginName;
        this.inventoryArgument = new InventoryArgument(commandManager, arguments);
        this.toPage = toPage;
    }

    @Override
    protected void serializeProperties(@NonNull ConfigurationSection section) {
        section.set("type", "inventory");
        section.set("inventory", this.inventoryName);
        if (this.pluginName != null) section.set("plugin", this.pluginName);
        if (this.toPage != 1) section.set("to-page", this.toPage);
        List<String> arguments = this.getArguments();
        if (arguments != null && !arguments.isEmpty()) section.set("arguments", arguments);
    }

    @Override
    public String getInventory() {
        return this.inventoryName;
    }

    @Override
    public List<String> getArguments() {
        return this.inventoryArgument.getArguments();
    }

    @Override
    public int getToPage() {
        return this.toPage;
    }

    @Override
    public void onClick(@NonNull Player player, @NonNull InventoryClickEvent event, @NonNull InventoryEngine inventory, int slot, @NonNull Placeholders placeholders) {
        super.onClick(player, event, inventory, slot, placeholders);

        Menu fromInventory = inventory.getMenuInventory();
        List<Menu> oldInventories = inventory.getOldInventories();

        Optional<Menu> optional = this.pluginName == null ? this.inventoryManager.findInventory(this.inventoryName) : this.inventoryManager.findInventory(this.pluginName + ":" + this.inventoryName);
        if (optional.isEmpty()) {
            player.closeInventory();
            MessageUtils.message(inventory.getPlugin(), player, Message.INVENTORY_NOT_FOUND, "%name%", fromInventory.getFileName(), "%toName%", this.inventoryName, "%plugin%", this.pluginName == null ? "zMenu" : this.pluginName);
            return;
        }

        oldInventories.add(fromInventory);

        this.inventoryArgument.process(player,placeholders);

        Menu toInventory = optional.get();
        this.inventoryManager.openInventory(player, toInventory, this.toPage, oldInventories);
    }

}
