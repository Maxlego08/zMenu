package fr.maxlego08.menu.loader.permissible;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.annotation.AutoPermissibleLoader;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.PermissibleLoader;
import fr.maxlego08.menu.api.requirement.PlaceholderAction;
import fr.maxlego08.menu.api.variable.VariableScope;
import fr.maxlego08.menu.loader.ActionPlayerDataLoader;
import fr.maxlego08.menu.requirement.permissible.ZDataPermissible;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;

/**
 * Loads the {@code data} requirement, which reads what the {@code data} action writes.
 */
@AutoPermissibleLoader
public class DataPermissibleLoader extends PermissibleLoader {

    private final ButtonService buttonManager;

    public DataPermissibleLoader(ButtonService buttonManager) {
        super("data");
        this.buttonManager = buttonManager;
    }

    @Override
    public Permissible load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        String key = accessor.getString("key", null);
        String value = accessor.getString("value", null);
        String actionName = accessor.getString("action", null);
        PlaceholderAction action = actionName == null ? PlaceholderAction.EQUALS_STRING : PlaceholderAction.from(actionName);
        if (key == null) {
            Logger.info("The data requirement at " + path + " in " + file.getAbsolutePath() + " has no key", Logger.LogType.ERROR);
        } else if (actionName != null && value == null) {
            Logger.info("The data requirement of " + key + " at " + path + " in " + file.getAbsolutePath() + " has an action but no value to compare to", Logger.LogType.ERROR);
            key = null;
        }
        VariableScope scope = ActionPlayerDataLoader.readScope(accessor.getString("scope", "player"), path + "scope");

        List<Action> denyActions = this.loadAction(this.buttonManager, accessor, "deny", path, file);
        List<Action> successActions = this.loadAction(this.buttonManager, accessor, "success", path, file);
        return new ZDataPermissible(key, action, value, scope, accessor.getString("target", null), accessor.getBoolean("negate", false), denyActions, successActions);
    }
}
