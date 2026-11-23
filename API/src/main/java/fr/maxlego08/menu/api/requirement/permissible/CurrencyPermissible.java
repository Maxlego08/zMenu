package fr.maxlego08.menu.api.requirement.permissible;

import fr.maxlego08.menu.api.requirement.Action;
import fr.maxlego08.menu.api.requirement.Permissible;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public abstract class CurrencyPermissible extends Permissible {

    public CurrencyPermissible(@NotNull List<Action> denyActions,@NotNull List<Action> successActions) {
        super(denyActions, successActions);
    }

    @Nullable
    public abstract String getAmount();

    /**
     * @return the currency as written in the configuration, such as {@code VAULT} or {@code PLAYERPOINTS}, or null
     * when none is set
     */
    @Nullable
    public abstract String getCurrencyName();

}
