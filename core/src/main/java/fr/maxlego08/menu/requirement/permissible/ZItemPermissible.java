package fr.maxlego08.menu.requirement.permissible;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.item.ItemVerification;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.requirement.type.ItemPermissible;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;

public class ZItemPermissible extends ItemPermissible {

    private final ItemVerification itemVerification;
    private final MenuItem menuItemStack;
    private final int amount;

    public ZItemPermissible(MenuItem menuItemStack, int amount, List<Action> denyActions, List<Action> successActions, ItemVerification itemVerification) {
        super(denyActions, successActions);
        this.menuItemStack = menuItemStack;
        this.amount = amount;
        this.itemVerification = itemVerification;
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "item");
        if (this.menuItemStack != null) map.put("item", this.menuItemStack.serializeToMap());
        map.put("amount", this.amount);
        if (this.itemVerification != ItemVerification.SIMILAR) map.put("verification", this.itemVerification.name());
    }

    @Override
    public boolean hasPermission(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();

        if (this.menuItemStack == null) {
            return true;
        }

        PlayerInventory inventory = player.getInventory();
        int items = 0;
        ItemStack itemStack = this.menuItemStack.build(player, false, placeholders);

        for (int slot = 0; slot != 36; slot++) {
            ItemStack currentItemStack = inventory.getContents()[slot];
            if (currentItemStack != null) {
                ItemMeta itemMeta = currentItemStack.getItemMeta();
                switch (this.itemVerification) {
                    case SIMILAR:
                        if (currentItemStack.isSimilar(itemStack)) {
                            items += currentItemStack.getAmount();
                        }
                        break;
                    case MODELID:
                        if (itemMeta != null && itemMeta.hasCustomModelData() && String.valueOf(itemMeta.getCustomModelData()).equals(this.menuItemStack.getModelID())) {
                            items += currentItemStack.getAmount();
                        }
                        break;
                    case MATERIAL:
                        if (currentItemStack.getType() == itemStack.getType()) {
                            items += currentItemStack.getAmount();
                        }
                        break;
                }
            }
        }

        return items >= this.amount;
    }

    @Override
    public boolean isValid() {
        return this.menuItemStack != null;
    }


    @Override
    public @Nullable MenuItem getMenuItemStack() {
        return this.menuItemStack;
    }

    @Override
    public int getAmount() {
        return this.amount;
    }

}
