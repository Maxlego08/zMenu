package fr.maxlego08.menu.requirement.permissible;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.item.ItemVerification;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.requirement.type.ItemPermissible;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import fr.maxlego08.menu.itemstack.ZBuildContext;
import fr.maxlego08.menu.requirement.ItemMatcher;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;

public class ZItemPermissible extends ItemPermissible {

    private final ItemVerification itemVerification;
    private final MenuItem menuItemStack;
    private final ResolvableInt amount;

    public ZItemPermissible(MenuItem menuItemStack, int amount, List<Action> denyActions, List<Action> successActions, ItemVerification itemVerification) {
        this(menuItemStack, ResolvableInt.of(amount), denyActions, successActions, itemVerification);
    }

    public ZItemPermissible(MenuItem menuItemStack, @NotNull ResolvableInt amount, List<Action> denyActions, List<Action> successActions, ItemVerification itemVerification) {
        super(denyActions, successActions);
        this.menuItemStack = menuItemStack;
        this.amount = amount;
        this.itemVerification = itemVerification;
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "item");
        if (this.menuItemStack != null) map.put("item", this.menuItemStack.serializeToMap());
        if (this.amount.isDynamic()) map.put("amount", this.amount.getExpression());
        else if (this.amount.getResolvedValue() != 1) map.put("amount", this.amount.getResolvedValue());
        if (this.itemVerification != ItemVerification.SIMILAR) map.put("verification", this.itemVerification.name());
    }

    @Override
    public boolean hasPermission(@NotNull MenuContext context) {
        Player player = context.player();
        if (this.menuItemStack == null) return false;

        ItemStack target = this.menuItemStack.build(player, false, context.placeholders());
        if (target == null) return false;

        ZBuildContext buildContext = new ZBuildContext.Builder().player(player).placeholders(context.placeholders()).build();
        int required = Math.max(1, Resolvable.resolveOrDefault(buildContext, this.amount, 1));
        return ItemMatcher.count(player.getInventory(), target, this.itemVerification, this.menuItemStack.getModelID(), required) >= required;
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
    public @NotNull ResolvableInt getAmount() {
        return this.amount;
    }
}
