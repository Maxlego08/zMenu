package fr.maxlego08.menu.api.dialog.button;

import io.papermc.paper.registry.data.dialog.input.DialogInput;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * A button of a dialog that builds an input.
 */
public abstract class InputButton extends DialogButton<DialogInput> {
    /**
     * The key of the input.
     */
    protected String key;

    /**
     * Returns the key of the input: the name its value is sent back under when a button of the dialog is clicked.
     *
     * @return the key
     */
    @Contract(pure = true)
    @NotNull
    public String getKey() {
        return this.key;
    }

    /**
     * Sets the key of the input.
     *
     * @param key the key
     * @return this button
     */
    @Contract("_ -> this")
    public InputButton setKey(@NotNull String key) {
        this.key = key;
        return this;
    }
}
