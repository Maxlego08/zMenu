package fr.maxlego08.menu.api.requirement.type;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.Permissible;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Represents a condition where the player must have a given name.
 */
public abstract class PlayerNamePermissible extends Permissible {

    /**
     * Creates the permissible.
     *
     * @param denyActions    the actions run when the check fails
     * @param successActions the actions run when the check passes
     */
    public PlayerNamePermissible(@NotNull List<Action> denyActions,@NotNull List<Action> successActions) {
        super(denyActions, successActions);
    }

    /**
     * Gets the name the player must have.
     *
     * @return the player name, or null when none is set
     */
    @Nullable
    public abstract String getPlayerName();

}
