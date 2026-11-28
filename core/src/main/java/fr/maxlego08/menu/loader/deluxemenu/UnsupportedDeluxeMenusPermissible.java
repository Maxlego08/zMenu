package fr.maxlego08.menu.loader.deluxemenu;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.Permissible;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Stands for a DeluxeMenus requirement zMenu cannot check.
 * <p>
 * It always denies, so a check that cannot be evaluated never lets a player through. It cannot be
 * serialized, so a menu using it is reported instead of converted.
 */
public class UnsupportedDeluxeMenusPermissible extends Permissible {

    private final String description;

    public UnsupportedDeluxeMenusPermissible(String description, List<Action> denyActions) {
        super(denyActions, new ArrayList<>());
        this.description = description;
    }

    @Override
    public boolean hasPermission(@NotNull MenuContext context) {
        return false;
    }

    @Override
    public boolean isValid() {
        return true;
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        throw new UnsupportedOperationException("The DeluxeMenus requirement " + this.description + " has no zMenu equivalent");
    }
}
