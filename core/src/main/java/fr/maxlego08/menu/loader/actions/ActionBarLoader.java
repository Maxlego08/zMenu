package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.requirement.actions.ActionBarAction;
import org.jspecify.annotations.NonNull;

import java.io.File;

@AutoActionLoader
public class ActionBarLoader extends ActionLoader {

    public ActionBarLoader() {
        super("action", "actionbar");
    }

    @Override
    public Action load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        boolean miniMessage = accessor.getBoolean("minimessage", true);
        String message = accessor.getString("message");
        return new ActionBarAction(message, miniMessage);
    }
}
