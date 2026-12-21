package fr.maxlego08.menu.api.requirement.type;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.PlaceholderAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Represents a condition based on placeholders for permissions.
 */
public abstract class PlaceholderPermissible extends Permissible {

    /**
     * Creates the permissible.
     *
     * @param denyActions    the actions run when the check fails
     * @param successActions the actions run when the check passes
     */
    public PlaceholderPermissible(@NotNull List<Action> denyActions,@NotNull List<Action> successActions) {
        super(denyActions, successActions);
    }

    /**
     * Gets the action to be performed for the placeholder.
     *
     * @return The {@link PlaceholderAction}.
     */
    @Nullable
    public abstract PlaceholderAction getPlaceholderAction();

    /**
     * Gets the placeholder that will be used for the condition.
     *
     * @return The placeholder string.
     */
    @Nullable
    public abstract String getPlaceholder();

    /**
     * Gets the value that will be used for the specified action.
     *
     * @return The value string.
     */
    @Nullable
    public abstract String getValue();
}
