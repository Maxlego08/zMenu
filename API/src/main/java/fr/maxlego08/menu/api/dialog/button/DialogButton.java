package fr.maxlego08.menu.api.dialog.button;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.text.MetaUpdater;
import org.jetbrains.annotations.NotNull;

/**
 * A button of a dialog, built into a Paper dialog element each time the dialog opens.
 *
 * @param <T> the type of the built element
 */
public abstract class DialogButton<T> extends Button {

    /**
     * Adds the elements of this button to the context, called instead of {@link #build} when the button has a
     * custom render. Does nothing by default.
     *
     * @param context the context of the dialog being built
     */
    public void onRender(@NotNull DialogRenderContext<T, DialogInventory, MetaUpdater, MenuPlugin> context) {

    }

    /**
     * Builds the element of this button for the player of the context.
     *
     * @param context the context of the dialog being built
     * @return the element, or null to add nothing; null by default
     */
    public T build(@NotNull DialogRenderContext<T, DialogInventory, MetaUpdater, MenuPlugin> context) {
        return null;
    }
}
