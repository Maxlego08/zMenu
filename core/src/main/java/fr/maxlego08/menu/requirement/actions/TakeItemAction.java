package fr.maxlego08.menu.requirement.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionResult;
import fr.maxlego08.menu.api.item.ItemVerification;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.itemstack.ZBuildContext;
import fr.maxlego08.menu.requirement.ItemMatcher;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Takes items from the player. Nothing is taken unless the player holds the full amount, and the actions after this
 * one are skipped when the items could not be taken.
 */
public class TakeItemAction extends Action {

    private final ItemVerification itemVerification;
    private final MenuItem menuItemStack;
    private final boolean useCache;
    private final ResolvableInt amount;

    public TakeItemAction(MenuItem menuItemStack, boolean useCache, int amount, ItemVerification itemVerification) {
        this(menuItemStack, useCache, ResolvableInt.of(amount), itemVerification);
    }

    public TakeItemAction(MenuItem menuItemStack, boolean useCache, ResolvableInt amount, ItemVerification itemVerification) {
        this.menuItemStack = menuItemStack;
        this.useCache = useCache;
        this.amount = amount;
        this.itemVerification = itemVerification;
    }

    @Override
    protected void serializeProperties(@NotNull Map<String, Object> map) {
        map.put("type", "take-item");
        if (this.menuItemStack != null) map.put("item", this.menuItemStack.serializeToMap());
        if (this.useCache) map.put("use-cache", true);
        if (this.amount != null) {
            if (this.amount.isDynamic()) map.put("amount", this.amount.getExpression());
            else if (this.amount.getResolvedValue() != 1) map.put("amount", this.amount.getResolvedValue());
        }
        if (this.itemVerification != ItemVerification.SIMILAR) map.put("verification", this.itemVerification.name());
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        this.take(context);
    }

    @Override
    public boolean canStop() {
        return true;
    }

    @Override
    protected ActionResult executeChain(@NotNull MenuContext context) {
        return this.take(context) ? ActionResult.CONTINUE : ActionResult.STOP;
    }

    private boolean take(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        if (this.menuItemStack == null) {
            this.debugLog("Menu item stack is null | player=%s", player.getName());
            return false;
        }

        ItemStack targetItem = this.menuItemStack.build(player, this.useCache, placeholders);
        if (targetItem == null) {
            this.debugLog("Build failed - target item is null | player=%s", player.getName());
            return false;
        }

        ZBuildContext buildContext = new ZBuildContext.Builder().player(player).placeholders(placeholders).build();
        int requestedAmount = Resolvable.resolveOrDefault(buildContext, this.amount, 1);
        if (requestedAmount <= 0) {
            this.debugLog("Invalid amount=%d | player=%s", requestedAmount, player.getName());
            return false;
        }

        boolean taken = ItemMatcher.take(player.getInventory(), targetItem, this.itemVerification, this.menuItemStack.getModelID(), requestedAmount);
        this.debugLog("%s | player=%s item=%s amount=%d", taken ? "Taken" : "Not enough items, nothing taken", player.getName(), targetItem, requestedAmount);
        return taken;
    }

    private void debugLog(String format, Object... args) {
        if (this.debug) Logger.info("[TakeItem] " + String.format(format, args));
    }
}
