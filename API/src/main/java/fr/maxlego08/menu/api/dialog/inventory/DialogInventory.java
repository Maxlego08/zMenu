package fr.maxlego08.menu.api.dialog.inventory;

import fr.maxlego08.menu.api.dialog.DialogType;
import fr.maxlego08.menu.api.dialog.button.BodyButton;
import fr.maxlego08.menu.api.dialog.button.InputButton;
import fr.maxlego08.menu.api.dialog.option.ActionButtonRecord;
import fr.maxlego08.menu.api.dialog.option.DialogFallback;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.DialogBase;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * A dialog loaded from a file of the {@code dialogs} folder or registered in code: a menu shown as a Paper dialog.
 */
public interface DialogInventory extends Menu {

    /**
     * Builds the Paper dialog shown to a player, with its texts rendered for that player.
     *
     * @param player          the player the dialog is shown to
     * @param paperComponent  renders the texts
     * @param inventoryEngine the view of the menu being opened
     * @param placeholders    the placeholders of this opening
     * @return the dialog
     */
    Dialog buildDialog(@NotNull Player player, @NotNull MetaUpdater paperComponent, @NotNull MenuView inventoryEngine, @NotNull Placeholders placeholders);

    /**
     * Returns the {@code external-title}: the text of a button that opens this dialog from another one, such as a
     * dialog list.
     *
     * @return the external title as configured
     */
    @NotNull
    String getExternalTitle();

    /**
     * Returns whether the player can close the dialog with the escape key.
     *
     * @return true if escape closes the dialog
     */
    boolean canCloseWithEscape();

    /**
     * Sets whether the player can close the dialog with the escape key.
     *
     * @param canCloseWithEscape true if escape closes the dialog
     */
    void setCanCloseWithEscape(boolean canCloseWithEscape);

    /**
     * Returns the {@code after-action} as configured.
     *
     * @return the after action, a {@link DialogBase.DialogAfterAction} name or a placeholder
     */
    String getAfterAction();

    /**
     * Sets the {@code after-action}.
     *
     * @param afterAction a {@link DialogBase.DialogAfterAction} name or a placeholder
     */
    void setAfterAction(String afterAction);

    /**
     * Returns what the dialog does after a click.
     *
     * @return what the dialog does after a click, a fixed value or a placeholder resolved each time the dialog opens
     */
    @NotNull ResolvableEnum<DialogBase.DialogAfterAction> getAfterActionResolvable();

    /**
     * Sets what the dialog does after a click.
     *
     * @param afterAction a fixed value or a placeholder resolved each time the dialog opens
     */
    void setAfterActionResolvable(@NotNull ResolvableEnum<DialogBase.DialogAfterAction> afterAction);

    /**
     * Returns whether the dialog pauses a singleplayer game while it is open.
     *
     * @return true if the dialog pauses the game
     */
    boolean isPause();

    /**
     * Sets whether the dialog pauses a singleplayer game while it is open.
     *
     * @param pause true if the dialog pauses the game
     */
    void setPause(boolean pause);

    /**
     * Returns the kind of the dialog.
     *
     * @return the dialog type
     */
    DialogType getDialogType();

    /**
     * Returns every element of the body, whatever their view requirements.
     *
     * @return the body elements
     */
    List<BodyButton> getBodyButtons();

    /**
     * Returns every input, whatever their view requirements.
     *
     * @return the inputs
     */
    List<InputButton> getInputButtons();

    /**
     * Replaces the elements of the body.
     *
     * @param bodyButtons the body elements
     */
    void setBodyButtons(List<BodyButton> bodyButtons);

    /**
     * Replaces the inputs.
     *
     * @param inputButtons the inputs
     */
    void setInputButtons(List<InputButton> inputButtons);

    /**
     * Returns every element of the body, as {@link #getBodyButtons()} does.
     *
     * @return the body elements
     */
    List<BodyButton> getDialogBodies();

    /**
     * Returns the elements of the body a player sees, with the view requirements applied.
     *
     * @param player the player to check
     * @return the visible body elements
     */
    List<BodyButton> getDialogBodies(Player player);

    /**
     * Returns every input, as {@link #getInputButtons()} does.
     *
     * @return the inputs
     */
    List<InputButton> getDialogInputs();

    /**
     * Return the list of inputs for a specific player with the view requirement applied
     * @param player the player to check
     * @return the list of inputs
     */
    List<InputButton> getDialogInputs(Player player);

    /**
     * The inventory opened instead of this dialog when the player's client is below
     * Minecraft 1.21.6 and therefore cannot render dialogs.
     *
     * @return the configured fallback, or null if none was configured
     */
    @Nullable
    default DialogFallback getFallbackInventory() {
        return null;
    }

    /**
     * Sets the inventory opened instead of this dialog on clients that cannot render dialogs.
     *
     * @param fallbackInventory the fallback inventory, may be null
     * @see #getFallbackInventory()
     */
    default void setFallbackInventory(@Nullable DialogFallback fallbackInventory) {
    }

    /**
     * Dialogs have no translated names.
     */
    @Override
    default Map<String, String> getTranslatedNames() {
        return Map.of();
    }
}
