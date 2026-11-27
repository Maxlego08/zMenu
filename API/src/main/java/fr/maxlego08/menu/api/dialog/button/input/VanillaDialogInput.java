package fr.maxlego08.menu.api.dialog.button.input;

import fr.maxlego08.menu.api.dialog.button.InputButton;
import fr.maxlego08.menu.api.dialog.DialogInputType;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.Template;
import org.jetbrains.annotations.NotNull;

public abstract class VanillaDialogInput extends InputButton {
    protected final DialogInputType dialogInputType;
    protected final Template label;

    protected VanillaDialogInput(@NotNull DialogInputType dialogInputType,@NotNull String label) {
        this.dialogInputType = dialogInputType;
        this.label = TextService.get().flow().compile(label);
    }

    public @NotNull DialogInputType getInputType() {
        return this.dialogInputType;
    }

    public @NotNull Template getLabel() {
        return this.label;
    }
}
