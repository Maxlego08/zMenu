package fr.maxlego08.menu.api.requirement.type;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.Permissible;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Represents a condition where the value of a placeholder must match a regular expression.
 */
public abstract class RegexPermissible extends Permissible {

    /**
     * Creates the permissible.
     *
     * @param denyActions    the actions run when the check fails
     * @param successActions the actions run when the check passes
     */
    public RegexPermissible(@NotNull List<Action> denyActions,@NotNull List<Action> successActions) {
        super(denyActions, successActions);
    }

    /**
     * Gets the regular expression the value must match.
     *
     * @return the pattern, or null when none is set
     */
    @Nullable
    public abstract Pattern getPattern();

    /**
     * Gets the placeholder whose value is checked.
     *
     * @return the placeholder, or null when none is set
     */
    @Nullable
    public abstract String getPlaceholder();

}
