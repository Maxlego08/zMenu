package fr.maxlego08.menu.loader.permissible;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.annotation.AutoPermissibleLoader;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.PermissibleLoader;
import fr.maxlego08.menu.api.requirement.PlaceholderAction;
import fr.maxlego08.menu.requirement.permissible.ZPlaceholderPermissible;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;
import java.util.Locale;

@AutoPermissibleLoader
public class PlaceholderPermissibleLoader extends PermissibleLoader {

    private final ButtonService buttonManager;

    public PlaceholderPermissibleLoader(ButtonService buttonManager) {
        super("placeholder");
        this.buttonManager = buttonManager;
    }

    @Override
    public Permissible load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        String strAction = accessor.getString("action");
        if (strAction == null) return null;
        PlaceholderAction action = PlaceholderAction.from(strAction.toUpperCase(Locale.ROOT));
        String placeholder = accessor.getString("placeholder", accessor.getString("placeHolder"));
        String value = accessor.getString("value");
        String targetPlayer = accessor.getString("target", null);
        boolean mathExpression = accessor.getBoolean("math", false);

        List<Action> denyActions = this.loadAction(this.buttonManager, accessor, "deny", path, file);
        List<Action> successActions = this.loadAction(this.buttonManager, accessor, "success", path, file);

        return new ZPlaceholderPermissible(action, placeholder, value, targetPlayer, denyActions, successActions, mathExpression);
    }
}
