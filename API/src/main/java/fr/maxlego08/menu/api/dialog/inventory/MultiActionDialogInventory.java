package fr.maxlego08.menu.api.dialog.inventory;

import fr.maxlego08.menu.api.dialog.option.ActionButtonRecord;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * A dialog of type {@link fr.maxlego08.menu.api.dialog.DialogType#MULTI_ACTION}: a list of action buttons.
 */
public interface MultiActionDialogInventory extends DialogInventory {

    /**
     * Returns the action buttons with their texts parsed for a player.
     *
     * @param player the player
     * @return a new list of buttons
     */
    List<ActionButtonRecord> getActionButtons(Player player);

    /**
     * Returns the action buttons as configured.
     *
     * @return the buttons
     */
    List<ActionButtonRecord> getActionButtons();

    /**
     * Adds an action button at the end of the list.
     *
     * @param actionButton the button
     */
    void addActionButton(ActionButtonRecord actionButton);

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

}
