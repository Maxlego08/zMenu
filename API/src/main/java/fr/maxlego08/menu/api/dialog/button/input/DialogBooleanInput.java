package fr.maxlego08.menu.api.dialog.button.input;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.dialog.DialogInputType;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.MiniMessageFlow;
import fr.robie.minimessageflow.TextTemplate;
import fr.robie.minimessageflow.Values;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * A checkbox input; its value is sent back as {@code onTrueText} or {@code onFalseText}.
 */
public class DialogBooleanInput extends VanillaDialogInput {
    private final TextTemplate initialValue;
    private final Supplier<Boolean> initialValueSupplier;
    private final TextTemplate onTrueText;
    private final TextTemplate onFalseText;

    /**
     * Creates a checkbox input.
     *
     * @param label        the label, a MiniMessage text
     * @param initialValue whether the box is checked when the dialog opens, {@code true} or a placeholder that renders
     *                     to it; anything else is false
     * @param onTrueText   the value sent back when the box is checked
     * @param onFalseText  the value sent back when the box is not checked
     */
    public DialogBooleanInput(
            @NotNull String label,
            @NotNull String initialValue,
            @NotNull String onTrueText,
            @NotNull String onFalseText
    ) {
        super(DialogInputType.BOOLEAN, label);
        MiniMessageFlow miniMessageFlow = TextService.get().flow();
        this.initialValue = miniMessageFlow.compileText(initialValue);
        this.initialValueSupplier = null;
        this.onTrueText = miniMessageFlow.compileText(onTrueText);
        this.onFalseText = miniMessageFlow.compileText(onFalseText);
    }

    /**
     * Returns the supplier of the initial value, used instead of the configured value when present.
     *
     * @return the supplier, empty when the configured value is used
     */
    public Optional<Supplier<Boolean>> getInitialValueSupplierX() {
        return Optional.ofNullable(this.initialValueSupplier);
    }

    @Override
    public DialogInput build(@NotNull DialogRenderContext<DialogInput, DialogInventory, MetaUpdater, MenuPlugin> context) {
        Placeholders placeholders = context.getPlaceholders();
        Player player = context.getPlayer();

        String key = this.key;
        Values values = placeholders.values();

        Component label = this.getLabel().render(values, player);
        boolean initialValue = this.getInitialValueSupplierX().map(Supplier::get).orElseGet(() -> Boolean.parseBoolean(this.initialValue.render(values, player)));

        String onTrueText = this.onTrueText.render(values, player);
        String onFalseText = this.onFalseText.render(values, player);

        return DialogInput.bool(key, label, initialValue, onTrueText, onFalseText);
    }
}
