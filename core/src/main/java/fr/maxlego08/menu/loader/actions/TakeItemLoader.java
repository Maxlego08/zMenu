package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.item.ItemVerification;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import fr.maxlego08.menu.requirement.ItemMatcher;
import fr.maxlego08.menu.requirement.actions.TakeItemAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Map;

@AutoActionLoader
public class TakeItemLoader extends ActionLoader {
    private final MenuPlugin menuPlugin;

    public TakeItemLoader(MenuPlugin menuPlugin) {
        super("take_item", "take-item");
        this.menuPlugin = menuPlugin;
    }

    @Override
    public @Nullable Action load(@NotNull String path, @NotNull TypedMapAccessor accessor, @NotNull File file) {
        MenuItem menuItemStack;
        if (accessor.contains("item")) {
            menuItemStack = this.menuPlugin.getItemStackService().load(file, (Map<String, Object>) accessor.getObject("item"));
        } else {
            menuItemStack = this.menuPlugin.getItemStackService().load(file, accessor.map());
        }

        boolean useCache = accessor.getBoolean("use-cache", false);
        ResolvableInt amount = ResolvableInt.autoOrNull(accessor.getString("amount", "1"));
        ItemVerification itemVerification = ItemMatcher.parseVerification(accessor.getString("verification", null));
        return new TakeItemAction(menuItemStack, useCache, amount, itemVerification);
    }
}
