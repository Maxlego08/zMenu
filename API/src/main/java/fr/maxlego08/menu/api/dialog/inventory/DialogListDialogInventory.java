package fr.maxlego08.menu.api.dialog.inventory;

import fr.maxlego08.menu.api.dialog.option.ActionButtonRecord;
import fr.maxlego08.menu.api.dialog.option.DialogListBackButton;
import fr.maxlego08.menu.api.dialog.option.DialogListEntry;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A dialog that shows one button per referenced dialog. Each button is labelled with the
 * {@code external-title} of its dialog (or its name when it has none) and opens that dialog.
 * <p>
 * Referenced dialogs are resolved and built when the list is opened. Dialogs whose
 * {@code open-requirement} the player does not meet are hidden from the list.
 */
public interface DialogListDialogInventory extends DialogInventory {

    /**
     * Returns the referenced dialogs, in the order of their buttons.
     *
     * @return the entries
     */
    @NotNull
    List<DialogListEntry> getEntries();

    /**
     * Adds a referenced dialog at the end of the list.
     *
     * @param entry the entry
     */
    void addEntry(@NotNull DialogListEntry entry);

    /**
     * Returns the number of columns of buttons.
     *
     * @return the number of columns
     */
    int getNumberOfColumns();

    /**
     * Sets the number of columns of buttons.
     *
     * @param numberOfColumns the number of columns
     */
    void setNumberOfColumns(int numberOfColumns);

    /**
     * Returns the width of the buttons.
     *
     * @return the width, in pixels
     */
    int getButtonWidth();

    /**
     * Sets the width of the buttons.
     *
     * @param buttonWidth the width, in pixels
     */
    void setButtonWidth(int buttonWidth);

    /**
     * Returns the button that brings the player back to this list from a dialog opened from it.
     *
     * @return the back button
     */
    @NotNull
    DialogListBackButton getBackButton();

    /**
     * Sets the button that brings the player back to this list from a dialog opened from it.
     *
     * @param backButton the back button
     */
    void setBackButton(@NotNull DialogListBackButton backButton);

    /**
     * Sets the exit button at the bottom of the list.
     *
     * @param actionButtonRecord the exit button, or null for none
     */
    void setExitActionButton(@Nullable ActionButtonRecord actionButtonRecord);

    /**
     * Returns the exit button with its texts parsed for a player.
     *
     * @param player the player
     * @return the exit button, or null if there is none
     */
    @Nullable
    ActionButtonRecord getExitActionButton(@NotNull Player player);

    /**
     * Returns the exit button as configured.
     *
     * @return the exit button, or null if there is none
     */
    @Nullable
    ActionButtonRecord getExitActionButton();

}
