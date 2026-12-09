package fr.maxlego08.menu.hooks.luckperms.loader;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.annotation.AutoPermissibleLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.PermissibleLoader;
import fr.maxlego08.menu.hooks.luckperms.ZLuckPermPermissible;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;

@AutoPermissibleLoader
@RequiresPlugin("LuckPerms")
public class LuckPermPermissibleLoader extends PermissibleLoader {

    private final ButtonService buttonManager;

    public LuckPermPermissibleLoader(ButtonService buttonManager) {
        super("luckperm");
        this.buttonManager = buttonManager;
    }

    @Override
    public Permissible load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        List<Action> denyActions = this.loadAction(this.buttonManager, accessor, "deny", path, file);
        List<Action> successActions = this.loadAction(this.buttonManager, accessor, "success", path, file);
        return new ZLuckPermPermissible(denyActions, successActions, accessor.getString("group"));
    }
}
