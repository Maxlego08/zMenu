package fr.maxlego08.menu.requirement.actions;

import fr.maxlego08.menu.ZInventoryManager;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.click.OpenItemIndex;
import fr.maxlego08.menu.common.utils.ActionHelper;
import fr.maxlego08.menu.itemstack.ZBuildContext;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;

/**
 * Gives the item that opens a menu, its {@code open-with-item}, as {@code /zm giveopenitem} does.
 */
public class OpenItemAction extends ActionHelper {

    private final TextTemplate menu;
    private final @Nullable ResolvableInt amount;
    private final @Nullable ResolvableInt uses;

    /**
     * @param menu   the name of the menu, see {@link fr.maxlego08.menu.click.OpenItemMenus#find(String)}
     * @param amount how many items, null for the amount of the item in the file
     * @param uses   the uses of each item, null for the ones of the file
     */
    public OpenItemAction(@NotNull String menu, @Nullable ResolvableInt amount, @Nullable ResolvableInt uses) {
        this.menu = TextService.text(menu);
        this.amount = amount;
        this.uses = uses;
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        String name = TextService.render(this.menu, context.placeholders(), player);
        ZBuildContext buildContext = new ZBuildContext.Builder().player(player).placeholders(context.placeholders()).build();
        int amount = Resolvable.resolveOrDefault(buildContext, this.amount, 0);
        int uses = Resolvable.resolveOrDefault(buildContext, this.uses, 0);
        if (this.amount != null && amount < 1 || this.uses != null && uses < 1) return;
        OpenItemIndex openItems = ((ZInventoryManager) context.plugin().getInventoryManager()).getOpenItems();
        context.plugin().getScheduler().runAtEntity(player, task -> {
            Optional<Menu> found = openItems.menus().find(name);
            if (found.isEmpty()) {
                Logger.info("The action open_item gave nothing to " + player.getName() + ": no menu is named " + name, Logger.LogType.WARNING);
            } else if (!openItems.give(player, found.get(), Math.min(amount, OpenItemIndex.MAXIMUM_AMOUNT), uses)) {
                Logger.info("The action open_item gave nothing to " + player.getName() + ": the menu " + name + " has no open-with-item, or its item cannot be built", Logger.LogType.WARNING);
            }
        });
    }

    @Override
    protected void serializeProperties(@NotNull Map<String, Object> map) {
        map.put("type", "open_item");
        map.put("menu", TextService.source(this.menu));
        put(map, "amount", this.amount);
        put(map, "uses", this.uses);
    }

    private static void put(Map<String, Object> map, String key, @Nullable ResolvableInt value) {
        if (value != null) map.put(key, value.isDynamic() ? value.getExpression() : value.getResolvedValue());
    }
}
