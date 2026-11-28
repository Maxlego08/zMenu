package fr.maxlego08.menu.requirement.permissible;

import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.PlacedItem;
import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class ZCheckInventoryPermissible extends Permissible {
    private final int slot;
    private final MenuItem menuItemStack;
    private final boolean requirePlayerItem;
    private final ItemStackSimilar itemStackSimilar;
    private final boolean isInPlayerInventory;
    private final boolean inSpigotInventory;

    public ZCheckInventoryPermissible(int slot, @Nullable MenuItem menuItemStack, boolean requirePlayerItem, boolean isInPlayerInventory, List<Action> denyActions, List<Action> successActions, ItemStackSimilar itemStackSimilar, boolean inSpigotInventory) {
        super(denyActions, successActions);
        this.slot = slot;
        this.menuItemStack = menuItemStack;
        this.requirePlayerItem = requirePlayerItem;
        this.isInPlayerInventory = isInPlayerInventory;
        this.itemStackSimilar = itemStackSimilar;
        this.inSpigotInventory = inSpigotInventory;
    }

    @Override
    public boolean hasPermission(@NotNull MenuContext context) {
        Player player = context.player();
        MenuView inventoryEngine = context.view().orElse(null);
        if (inventoryEngine == null && !(this.inSpigotInventory && this.isInPlayerInventory)) return false;
        Placeholders placeholders = context.placeholders();
        ItemStack itemStackA;
        if (this.inSpigotInventory) {
            if (this.isInPlayerInventory) {
                itemStackA = player.getInventory().getItem(this.slot);
            } else {
                Inventory spigotInventory = inventoryEngine.getInventory();
                itemStackA = spigotInventory.getItem(this.slot);
            }
        } else {
            Map<Integer, PlacedItem> items;
            if (this.isInPlayerInventory) {
                items = inventoryEngine.getPlayerInventoryItems();
            } else {
                items = inventoryEngine.getItems();
            }

            PlacedItem itemButton = items.get(this.slot);
            if (itemButton == null) {
                return false;
            }

            itemStackA = itemButton.getDisplayItem();
        }

        if (itemStackA == null) {
            return false;
        }

        if (this.requirePlayerItem && context.plugin().getDupeManager().isDupeItem(itemStackA)) {
            return false;
        }

        if (this.menuItemStack == null) return false;
        ItemStack itemStackB = this.menuItemStack.build(player, false, placeholders);
        return this.itemStackSimilar.isSimilar(itemStackA, itemStackB);
    }

    @Override
    protected void serializeProperties(@NotNull Map<String, Object> map) {
        map.put("type", "check-inventory");
        map.put("slot", this.slot);
        if (!"full".equalsIgnoreCase(this.itemStackSimilar.getName())) map.put("verification", this.itemStackSimilar.getName());
        if (this.menuItemStack != null) map.put("item", this.menuItemStack.serializeToMap());
        if (this.requirePlayerItem) map.put("require-player-item", true);
        if (this.isInPlayerInventory) map.put("is-player-inventory", true);
        if (this.inSpigotInventory) map.put("in-spigot-inventory", true);
    }

    @Override
    public boolean isValid() {
        return this.slot >= 0 && this.menuItemStack != null;
    }
}
