package fr.maxlego08.menu.hooks.jobs.loader;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.annotation.AutoPermissibleLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.PermissibleLoader;
import fr.maxlego08.menu.hooks.jobs.ZJobPermissible;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;

@AutoPermissibleLoader
@RequiresPlugin("Jobs")
public class JobPermissibleLoader extends PermissibleLoader {

    private final ButtonService buttonManager;

    public JobPermissibleLoader(ButtonService buttonManager) {
        super("job");
        this.buttonManager = buttonManager;
    }

    @Override
    public Permissible load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        List<Action> denyActions = this.loadAction(this.buttonManager, accessor, "deny", path, file);
        List<Action> successActions = this.loadAction(this.buttonManager, accessor, "success", path, file);
        return new ZJobPermissible(denyActions, successActions, accessor.getString("job"));
    }
}
