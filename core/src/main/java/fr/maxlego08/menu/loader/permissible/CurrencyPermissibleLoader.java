package fr.maxlego08.menu.loader.permissible;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.annotation.AutoPermissibleLoader;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.PermissibleLoader;
import fr.maxlego08.menu.requirement.permissible.ZCurrencyPermissible;
import fr.traqueur.currencies.Currencies;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;
import java.util.Locale;

@AutoPermissibleLoader
public class CurrencyPermissibleLoader extends PermissibleLoader {

    private final ButtonService buttonManager;

    public CurrencyPermissibleLoader(ButtonService buttonManager) {
        super("money");
        this.buttonManager = buttonManager;
    }

    @Override
    public Permissible load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        List<Action> denyActions = this.loadAction(this.buttonManager, accessor, "deny", path, file);
        List<Action> successActions = this.loadAction(this.buttonManager, accessor, "success", path, file);
        String amount = accessor.getString("amount");
        Currencies currencies = Currencies.valueOf(accessor.getString("currency", Currencies.VAULT.name()).toUpperCase(Locale.ROOT));
        String economyName = accessor.getString("economy", null);
        return new ZCurrencyPermissible(denyActions, successActions, currencies, amount, economyName);
    }
}
