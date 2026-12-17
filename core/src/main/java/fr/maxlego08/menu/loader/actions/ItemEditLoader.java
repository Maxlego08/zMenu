package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.requirement.actions.ItemEditAction;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.Map;

@AutoActionLoader
public class ItemEditLoader extends ActionLoader {
    private final MenuPlugin menuPlugin;

    public ItemEditLoader(MenuPlugin menuPlugin) {
        super("item_edit", "item-edit");
        this.menuPlugin = menuPlugin;
    }

    @Override
    public Action load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        MenuItem menuItemStack = this.menuPlugin.getItemStackService().load(file, (Map<String, Object>) accessor.getObject("item"));
        String slot = accessor.getString("slot");
        return new ItemEditAction(menuItemStack, slot);
    }
}
