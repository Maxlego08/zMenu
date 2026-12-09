package fr.maxlego08.menu.loader.permissible;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.annotation.AutoPermissibleLoader;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.PermissibleLoader;
import fr.maxlego08.menu.requirement.permissible.ZPermissionPermissible;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;

@AutoPermissibleLoader
public class PermissionPermissibleLoader extends PermissibleLoader {

    private final ButtonService buttonManager;

    public PermissionPermissibleLoader(ButtonService buttonManager) {
        super("permission");
        this.buttonManager = buttonManager;
    }

    @Override
    public Permissible load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        List<Action> denyActions = this.loadAction(this.buttonManager, accessor, "deny", path, file);
        List<Action> successActions = this.loadAction(this.buttonManager, accessor, "success", path, file);
        return new ZPermissionPermissible(accessor.getString("permission"), denyActions, successActions);
    }
}
