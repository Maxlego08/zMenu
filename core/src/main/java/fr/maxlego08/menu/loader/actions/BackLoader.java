package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.requirement.actions.BackAction;
import org.jspecify.annotations.NonNull;

import java.io.File;

@AutoActionLoader
public class BackLoader extends ActionLoader {

    private final MenuPlugin plugin;

    public BackLoader(MenuPlugin plugin) {
        super("back");
        this.plugin = plugin;
    }

    @Override
    public Action load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        return new BackAction(this.plugin.getInventoryManager());
    }
}
