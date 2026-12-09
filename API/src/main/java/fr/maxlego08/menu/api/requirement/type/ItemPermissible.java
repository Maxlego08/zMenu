package fr.maxlego08.menu.api.requirement.type;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Represents a condition where a player is required to have a specific item.
 */
public abstract class ItemPermissible extends Permissible {

    /**
     * Creates the permissible.
     *
     * @param denyActions    the actions run when the check fails
     * @param successActions the actions run when the check passes
     */
    public ItemPermissible(@NotNull List<Action> denyActions,@NotNull List<Action> successActions) {
        super(denyActions, successActions);
    }

    /**
     * Gets the MenuItemStack that the player must have.
     *
     * @return The required MenuItemStack.
     */
    @Nullable
    public abstract MenuItem getMenuItemStack();

    /**
     * Gets the number of items that the player must have at least: a number, or a placeholder expression resolved for
     * each player. An amount below 1 requires one item.
     *
     * @return The required amount.
     */
    public abstract @NotNull ResolvableInt getAmount();
}
