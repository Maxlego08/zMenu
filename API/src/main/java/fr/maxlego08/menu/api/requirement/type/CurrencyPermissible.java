package fr.maxlego08.menu.api.requirement.type;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.Permissible;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Represents a condition where a player must have an amount of a currency.
 */
public abstract class CurrencyPermissible extends Permissible {

    /**
     * Creates the permissible.
     *
     * @param denyActions    the actions run when the check fails
     * @param successActions the actions run when the check passes
     */
    public CurrencyPermissible(@NotNull List<Action> denyActions,@NotNull List<Action> successActions) {
        super(denyActions, successActions);
    }

    /**
     * Gets the amount the player must have, as written in the configuration (it may hold placeholders).
     *
     * @return the amount, or null when none is set
     */
    @Nullable
    public abstract String getAmount();

    /**
     * Gets the currency.
     *
     * @return the currency as written in the configuration, such as {@code VAULT} or {@code PLAYERPOINTS}, or null
     * when none is set
     */
    @Nullable
    public abstract String getCurrencyName();

}
