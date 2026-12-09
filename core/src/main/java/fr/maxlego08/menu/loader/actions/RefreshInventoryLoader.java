package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.requirement.actions.RefreshInventoryAction;
import org.jspecify.annotations.NonNull;

import java.io.File;

@AutoActionLoader
public class RefreshInventoryLoader extends ActionLoader {

    public RefreshInventoryLoader() {
        super("refresh-inventory", "ri", "refresh inventory");
    }

    @Override
    public Action load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        return new RefreshInventoryAction();
    }
}
