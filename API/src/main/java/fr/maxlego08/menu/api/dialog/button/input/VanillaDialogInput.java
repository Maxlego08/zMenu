package fr.maxlego08.menu.api.dialog.button.input;

import fr.maxlego08.menu.api.dialog.button.InputButton;
import fr.maxlego08.menu.api.dialog.DialogInputType;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.Template;
import org.jetbrains.annotations.NotNull;

/**
 * An input built into one of Paper's dialog inputs, with a label shown next to it.
 */
public abstract class VanillaDialogInput extends InputButton {
    /**
     * The kind of the input.
     */
    protected final DialogInputType dialogInputType;
    /**
     * The compiled label.
     */
    protected final Template label;

    /**
     * Creates an input, compiling its label.
     *
     * @param dialogInputType the kind of the input
     * @param label           the label, a MiniMessage text
     */
    protected VanillaDialogInput(@NotNull DialogInputType dialogInputType,@NotNull String label) {
        this.dialogInputType = dialogInputType;
        this.label = TextService.get().flow().compile(label);
    }

    /**
     * Returns the kind of the input.
     *
     * @return the input type
     */
    public @NotNull DialogInputType getInputType() {
        return this.dialogInputType;
    }

    /**
     * Returns the compiled label.
     *
     * @return the label
     */
    public @NotNull Template getLabel() {
        return this.label;
    }
}
