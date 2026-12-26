package fr.maxlego08.menu.api.requirement.type;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.PlaceholderAction;
import fr.maxlego08.menu.api.variable.VariableScope;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Checks a value written by the {@code data} action: that it exists, or how it compares to another value.
 *
 * @since 1.2.0.0
 */
public abstract class DataPermissible extends Permissible {

    /**
     * Creates the permissible.
     *
     * @param denyActions    the actions run when the check fails
     * @param successActions the actions run when the check passes
     */
    public DataPermissible(@NotNull List<Action> denyActions, @NotNull List<Action> successActions) {
        super(denyActions, successActions);
    }

    /**
     * Returns the name of the value.
     *
     * @return the key, as written
     */
    @Nullable
    public abstract String getKey();

    /**
     * Returns how the stored value is compared to {@link #getValue()}.
     *
     * @return the comparison, not used without a value
     */
    @Nullable
    public abstract PlaceholderAction getAction();

    /**
     * Returns what the stored value is compared to.
     *
     * @return the value, as written, null when the data only has to exist
     */
    @Nullable
    public abstract String getValue();

    /**
     * Returns who the value belongs to.
     *
     * @return the scope, the player by default
     */
    @NotNull
    public abstract VariableScope getScope();

    /**
     * Tells whether the check passes when the data is missing or does not match, instead of when it matches.
     *
     * @return true when the check is inverted
     */
    public abstract boolean isNegated();
}
