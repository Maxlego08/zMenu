package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.common.utils.ActionHelper;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class ItemGiveAction extends ActionHelper {

    private final MenuItem menuItemStack;

    public ItemGiveAction(MenuItem menuItemStack) {
        this.menuItemStack = menuItemStack;
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "item-give");
        map.put("item", this.menuItemStack.serializeToMap());
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        ItemStack itemStack = this.menuItemStack.build(player);

        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(itemStack);
        if (!leftovers.isEmpty()) {
            leftovers.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
        }

        player.updateInventory();
    }
}
