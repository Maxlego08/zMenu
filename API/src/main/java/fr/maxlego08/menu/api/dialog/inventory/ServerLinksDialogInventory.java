package fr.maxlego08.menu.api.dialog.inventory;

import fr.maxlego08.menu.api.dialog.option.ActionButtonRecord;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * A dialog of type {@link fr.maxlego08.menu.api.dialog.DialogType#SERVER_LINKS}: the server links, as buttons.
 */
public interface ServerLinksDialogInventory extends DialogInventory {

    /**
     * Sets the exit button at the bottom of the dialog.
     *
     * @param actionButtonRecord the exit button, or null for none
     */
    void setExitActionButton(ActionButtonRecord actionButtonRecord);

    /**
     * Returns the exit button with its texts parsed for a player.
     *
     * @param player the player
     * @return the exit button, or null if there is none
     */
    ActionButtonRecord getExitActionButton(@NotNull Player player);

    /**
     * Returns the exit button as configured.
     *
     * @return the exit button, or null if there is none
     */
    ActionButtonRecord getExitActionButton();

}
