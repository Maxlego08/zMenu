package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.requirement.actions.CurrencyWithdrawAction;
import fr.traqueur.currencies.Currencies;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.Locale;

@AutoActionLoader
public class CurrencyWithdrawLoader extends ActionLoader {
    public static final String DEFAULT_REASON = "no reason";

    public CurrencyWithdrawLoader() {
        super("withdraw", "money remove");
    }

    @Override
    public Action load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        String bigDecimal = accessor.getString("amount");
        Currencies currencies = Currencies.valueOf(accessor.getString("currency", Currencies.VAULT.name()).toUpperCase(Locale.ROOT));
        String economyName = accessor.getString("economy", null);
        String reason = accessor.getString("reason", DEFAULT_REASON);
        return new CurrencyWithdrawAction(bigDecimal, currencies, economyName, reason);
    }
}
