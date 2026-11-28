package fr.maxlego08.menu.requirement.permissible;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.type.CurrencyPermissible;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TextTemplate;
import fr.traqueur.currencies.Currencies;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class ZCurrencyPermissible extends CurrencyPermissible {

    private final Currencies currencies;
    private final String economyName;
    private final TextTemplate amount;

    public ZCurrencyPermissible(List<Action> denyActions, List<Action> successActions, Currencies currencies, String amount, String economyName) {
        super(denyActions, successActions);
        this.currencies = currencies;
        this.economyName = economyName;
        this.amount = TextService.text(amount);
    }

    @Override
    public String getAmount() {
        return TextService.source(this.amount);
    }

    @Override
    public String getCurrencyName() {
        return this.currencies == null ? null : this.currencies.name();
    }

    public Currencies getCurrency() {
        return this.currencies;
    }

    @Override
    public boolean hasPermission(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        String result = TextService.render(this.amount, placeholders, player);
        BigDecimal bigDecimal = new BigDecimal(result);
        BigDecimal amount = this.currencies.getBalance(player.getUniqueId(), this.economyName == null ? "default" : this.economyName);
        return amount.compareTo(bigDecimal) >= 0;
    }

    @Override
    public boolean isValid() {
        return this.currencies != null && this.amount != null;
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "money");
        map.put("amount", TextService.source(this.amount));
        if (this.currencies != Currencies.VAULT) map.put("currency", this.currencies.name());
        if (this.economyName != null) map.put("economy", this.economyName);
    }
}
