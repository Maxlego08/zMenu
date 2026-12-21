package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.ActionResult;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.ActionHelper;
import fr.maxlego08.menu.loader.actions.CurrencyWithdrawLoader;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.minimessageflow.TextTemplate;
import fr.traqueur.currencies.Currencies;
import fr.traqueur.currencies.TransactionResult;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.math.BigDecimal;
import java.util.Map;

public class CurrencyWithdrawAction extends ActionHelper {

    private final TextTemplate amount;
    private final Currencies currencies;
    private final String economyName;
    private final TextTemplate reason;

    public CurrencyWithdrawAction(String amount, Currencies currencies, String economyName, String reason) {
        this.amount = TextService.text(amount);
        this.currencies = currencies;
        this.economyName = economyName;
        this.reason = TextService.text(reason);
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        this.withdraw(player, placeholders);
    }

    @Override
    public boolean canStop() {
        return true;
    }

    /**
     * Takes the money and stops the actions after this one when it could not be taken.
     *
     * <p>This is the point of the action: a shop button is configured as "take the money" followed
     * by "give the reward", and the reward must not be handed over when the payment failed.</p>
     */
    @Override
    protected ActionResult executeChain(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();

        TransactionResult result = this.withdraw(player, placeholders);
        if (result == null) {
            this.send(context, player, Message.CURRENCY_ERROR);
            return ActionResult.STOP;
        }

        switch (result.getStatus()) {
            case SUCCESS:
                return ActionResult.CONTINUE;

            case INSUFFICIENT_FUNDS:
                this.send(context, player, Message.CURRENCY_NOT_ENOUGH);
                return ActionResult.STOP;

            case UNSUPPORTED:
                Logger.info("The currency " + this.currencies.name() + " cannot take money safely: "
                        + result.getErrorMessage() + " Nothing was taken and the following actions were skipped.",
                        Logger.LogType.ERROR);
                this.send(context, player, Message.CURRENCY_ERROR);
                return ActionResult.STOP;

            default:
                Logger.info("Could not take " + result.getAmount() + " " + this.currencies.name()
                        + " from " + player.getName() + ": " + result.getErrorMessage(), Logger.LogType.ERROR);
                this.send(context, player, Message.CURRENCY_ERROR);
                return ActionResult.STOP;
        }
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "withdraw");
        map.put("amount", TextService.source(this.amount));
        if (this.currencies != Currencies.VAULT) map.put("currency", this.currencies.name());
        if (this.economyName != null) map.put("economy", this.economyName);
        if (!CurrencyWithdrawLoader.DEFAULT_REASON.equals(TextService.source(this.reason))) map.put("reason", TextService.source(this.reason));
    }

    private void send(MenuContext context, Player player, Message message) {
        MessageUtils.messageWO(player, message);
    }

    /**
     * @return The outcome of the withdrawal, or null when the configured amount is not a number.
     */
    private TransactionResult withdraw(Player player, Placeholders placeholders) {

        BigDecimal parsedAmount;
        try {
            parsedAmount = new BigDecimal(TextService.render(this.amount, placeholders, player));
        } catch (NumberFormatException exception) {
            Logger.info("The amount \"" + TextService.source(this.amount) + "\" of a currency withdraw action is not a valid number.", Logger.LogType.ERROR);
            return null;
        }

        return this.currencies.withdrawIfSufficient(player.getUniqueId(), parsedAmount,
                this.economyName == null ? "default" : this.economyName,
                TextService.render(this.reason, placeholders, player));
    }
}
