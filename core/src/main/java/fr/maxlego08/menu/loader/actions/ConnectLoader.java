package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.requirement.actions.ConnectAction;
import org.jspecify.annotations.NonNull;

import java.io.File;

@AutoActionLoader
public class ConnectLoader extends ActionLoader {

    private final MenuPlugin plugin;

    public ConnectLoader(MenuPlugin plugin) {
        super("connect");
        this.plugin = plugin;
    }

    @Override
    public Action load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        String server = accessor.getString("server", "hub");
        return new ConnectAction(server, this.plugin);
    }
}
