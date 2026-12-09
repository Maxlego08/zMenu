package fr.maxlego08.menu.api.requirement.type;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.item.ItemSource;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.rule.Rule;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Represents a condition where the player must have items matching a {@link Rule}.
 */
public abstract class RulePermissible extends Permissible {

    /**
     * Creates the permissible.
     *
     * @param denyActions    the actions run when the check fails
     * @param successActions the actions run when the check passes
     */
    public RulePermissible(@NotNull List<Action> denyActions, @NotNull List<Action> successActions) {
        super(denyActions, successActions);
    }

    /**
     * Gets the rule the items must match.
     *
     * @return the rule
     */
    @NotNull
    public abstract Rule getRule();

    /**
     * Gets where the items are looked for.
     *
     * @return the item source
     */
    @NotNull
    public abstract ItemSource getItemSource();

    /**
     * Gets how many matching items the player must have.
     *
     * @return the amount
     */
    public abstract int getAmount();
}
