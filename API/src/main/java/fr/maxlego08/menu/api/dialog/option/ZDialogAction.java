package fr.maxlego08.menu.api.dialog.option;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.button.DialogButton;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.text.Placeholders;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The action of a dialog button, read by a {@link fr.maxlego08.menu.api.dialog.DialogActionLoader} and built into a
 * Paper action each time the dialog opens.
 */
public interface ZDialogAction {

    /**
     * Builds the Paper action for one opening of the dialog.
     *
     * @param inputs          the inputs of the dialog, whose values the action can read
     * @param player          the player the dialog is shown to
     * @param plugin          the plugin
     * @param inventoryEngine the view of the dialog being opened
     * @param button          the button the action belongs to, or null for a footer button of the dialog
     * @param placeholders    the placeholders of this opening
     * @return the action, or null for a button that does nothing
     */
    @Nullable
    DialogAction build(@NotNull List<@NotNull DialogInput> inputs, @NotNull Player player, @NotNull MenuPlugin plugin, @NotNull MenuView inventoryEngine, @Nullable DialogButton<?> button, @NotNull Placeholders placeholders);

}
