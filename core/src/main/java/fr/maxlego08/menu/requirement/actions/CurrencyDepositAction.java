package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.common.utils.ActionHelper;
import fr.maxlego08.menu.loader.actions.CurrencyDepositLoader;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.minimessageflow.TextTemplate;
import fr.traqueur.currencies.Currencies;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.math.BigDecimal;
import java.util.Map;

public class CurrencyDepositAction extends ActionHelper {

    private final TextTemplate amount;
    private final Currencies currencies;
    private final String economyName;
    private final TextTemplate reason;

    public CurrencyDepositAction(String amount, Currencies currencies, String economyName, String reason) {
        this.amount = TextService.text(amount);
        this.currencies = currencies;
        this.economyName = economyName;
        this.reason = TextService.text(reason);
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        BigDecimal amount;
        try {
            amount = new BigDecimal(TextService.render(this.amount, placeholders, player));
        } catch (NumberFormatException exception) {
            Logger.info("The amount \"" + TextService.source(this.amount) + "\" of a currency deposit action is not a valid number.", Logger.LogType.ERROR);
            return;
        }
        this.currencies.deposit(player.getUniqueId(), amount, this.economyName == null ? "default" : this.economyName, TextService.render(this.reason, placeholders, player));
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "deposit");
        map.put("amount", TextService.source(this.amount));
        if (this.currencies != Currencies.VAULT) map.put("currency", this.currencies.name());
        if (this.economyName != null) map.put("economy", this.economyName);
        if (!CurrencyDepositLoader.DEFAULT_REASON.equals(TextService.source(this.reason))) map.put("reason", TextService.source(this.reason));
    }
}
