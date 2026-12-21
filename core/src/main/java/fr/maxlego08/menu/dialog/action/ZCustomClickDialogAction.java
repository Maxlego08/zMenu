package fr.maxlego08.menu.dialog.action;

import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.button.DialogButton;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.dialog.option.ZDialogAction;
import fr.maxlego08.menu.dialog.ZDialogManager;
import fr.maxlego08.menu.zcore.logger.Logger;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.*;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.temporal.TemporalAmount;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A dialog button running zMenu actions. Once the values of the inputs are read and checked, the answer is announced
 * ({@link fr.maxlego08.menu.api.event.DialogResponseEvent}, then the response handlers of the button), then the actions
 * run unless it was cancelled.
 */
public class ZCustomClickDialogAction implements ZDialogAction {
    private final @NotNull String button;
    private final @NotNull List<@NotNull Requirement> requirements;
    private final int usageLimit;
    private final @Nullable TemporalAmount actionDurationLimit;
    private final Map<String, Boolean> enablePlaceholders;

    /**
     * @param button The name of the button, given to the response handlers: its key in the dialog file.
     */
    public ZCustomClickDialogAction(@NotNull String button, @NotNull List<@NotNull Requirement> requirements, int usageLimit, @Nullable TemporalAmount actionDurationLimit,
                                    Map<String, Boolean> enablePlaceholders) {
        this.button = button;
        this.requirements = requirements;
        this.usageLimit = usageLimit;
        this.actionDurationLimit = actionDurationLimit;
        this.enablePlaceholders = enablePlaceholders;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ZCustomClickDialogAction action && this.usageLimit == action.usageLimit
                && this.button.equals(action.button) && this.requirements.equals(action.requirements)
                && Objects.equals(this.actionDurationLimit, action.actionDurationLimit) && Objects.equals(this.enablePlaceholders, action.enablePlaceholders);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.button, this.requirements, this.usageLimit, this.actionDurationLimit, this.enablePlaceholders);
    }

    @Override
    public DialogAction build(@NotNull List<@NotNull DialogInput> inputs, @NotNull Player player, @NotNull MenuPlugin plugin, @NotNull MenuView inventoryEngine, @Nullable DialogButton<?> button, @NotNull Placeholders placeholders) {
        return plugin.getDialogManager().clickAction(player, (clicker, view) -> {
            Map<String, String> values = new LinkedHashMap<>();
            for (DialogInput input : view == null ? List.<DialogInput>of() : inputs) {
                String key = input.key();
                String value;
                String typeKey;

                switch (input) {
                    case NumberRangeDialogInput numberRange -> {
                        Float number = view.getFloat(key);
                        if (!isInRange(numberRange, number)) {
                            reject(clicker, key, number);
                            return;
                        }
                        value = String.valueOf(number);
                        typeKey = "number-range";
                    }
                    case TextDialogInput text -> {
                        value = view.getText(key);
                        if (!isValidText(text, value)) {
                            reject(clicker, key, value == null ? null : value.length() + " characters");
                            return;
                        }
                        typeKey = "text";
                    }
                    case BooleanDialogInput booleanInput -> {
                        Boolean checked = view.getBoolean(key);
                        if (checked == null) {
                            reject(clicker, key, null);
                            return;
                        }
                        value = String.valueOf(checked);
                        placeholders.register(key + "_text", checked ? booleanInput.onTrue() : booleanInput.onFalse());
                        typeKey = "boolean";
                    }
                    case SingleOptionDialogInput singleOption -> {
                        value = view.getText(key);
                        if (!isEntry(singleOption, value)) {
                            reject(clicker, key, value);
                            return;
                        }
                        typeKey = "single-option";
                    }
                    default -> {
                        continue;
                    }
                }

                values.put(key, value);
                if (this.enablePlaceholders.getOrDefault(typeKey, this.enablePlaceholders.getOrDefault("", false))) {
                    placeholders.register(key, value);
                } else {
                    placeholders.registerRaw(key, value);
                }
            }

            if (plugin.getDialogManager() instanceof ZDialogManager dialogs && !dialogs.respond(clicker, this.button, values)) return;
            for (Requirement requirement : this.requirements) {
                requirement.execute(plugin.getInventoryManager().context(clicker, null, placeholders, MenuTrigger.DIALOG));
            }

        }, this.usageLimit, this.actionDurationLimit);
    }

    /**
     * A number the dialog could have sent: finite, between the ends of the slider and on one of its steps. The client
     * sends the values, so a modified client could send any other.
     */
    static boolean isInRange(@NotNull NumberRangeDialogInput input, @Nullable Float number) {
        if (number == null || !Float.isFinite(number)) return false;
        float min = Math.min(input.start(), input.end());
        float max = Math.max(input.start(), input.end());
        double tolerance = Math.max(1.0E-4, (max - min) * 1.0E-5);
        if (number < min - tolerance || number > max + tolerance) return false;
        Float step = input.step();
        if (step == null || step <= 0) return true;
        double steps = (number - input.start()) / step;
        return Math.abs(steps - Math.rint(steps)) * step <= tolerance;
    }

    static boolean isValidText(@NotNull TextDialogInput input, @Nullable String text) {
        if (text == null || text.length() > input.maxLength()) return false;
        return input.multiline() != null || (text.indexOf('\n') < 0 && text.indexOf('\r') < 0);
    }

    static boolean isEntry(@NotNull SingleOptionDialogInput input, @Nullable String id) {
        if (id == null) return false;
        for (SingleOptionDialogInput.OptionEntry entry : input.entries()) {
            if (entry.id().equals(id)) return true;
        }
        return false;
    }

    private static void reject(@NotNull Player player, @NotNull String key, @Nullable Object value) {
        Logger.info("Ignored a dialog click of " + player.getName() + ": the input " + key + " holds a value the dialog cannot send (" + value + ")", Logger.LogType.WARNING);
    }
}
