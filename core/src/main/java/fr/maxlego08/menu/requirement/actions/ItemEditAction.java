package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.itemstack.ZBuildContext;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.common.utils.ActionHelper;
import fr.maxlego08.menu.placeholder.ItemPlaceholders;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class ItemEditAction extends ActionHelper {

    private final MenuItem menuItemStack;
    private final String slot;

    public ItemEditAction(MenuItem menuItemStack, String slot) {
        this.menuItemStack = menuItemStack;
        this.slot = slot;
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "item-edit");
        map.put("item", this.menuItemStack.serializeToMap());
        if (this.slot != null) map.put("slot", this.slot);
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        ItemStack item = ItemPlaceholders.getItem(player, this.slot);

        this.menuItemStack.build(new ZBuildContext.Builder().player(player).useCache(false).baseItemStack(item).build());
    }
}
