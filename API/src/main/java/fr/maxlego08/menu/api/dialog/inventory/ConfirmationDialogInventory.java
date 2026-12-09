package fr.maxlego08.menu.api.dialog.inventory;

import fr.maxlego08.menu.api.dialog.option.ActionButtonRecord;

/**
 * A dialog of type {@link fr.maxlego08.menu.api.dialog.DialogType#CONFIRMATION}: a yes and a no button.
 */
public interface ConfirmationDialogInventory extends DialogInventory {

    /**
     * Returns the yes button.
     *
     * @return the yes button
     */
    ActionButtonRecord getYesActionButtonRecord();

    /**
     * Returns the no button.
     *
     * @return the no button
     */
    ActionButtonRecord getNoActionButtonRecord();

    /**
     * Sets the label of the yes button.
     *
     * @param yesText the label, a MiniMessage text
     */
    void setYesText(String yesText);

    /**
     * Sets the label of the no button.
     *
     * @param noText the label, a MiniMessage text
     */
    void setNoText(String noText);

    /**
     * Sets the tooltip of the yes button.
     *
     * @param yesTooltip the tooltip, a MiniMessage text
     */
    void setYesTooltip(String yesTooltip);

    /**
     * Sets the tooltip of the no button.
     *
     * @param noTooltip the tooltip, a MiniMessage text
     */
    void setNoTooltip(String noTooltip);

    /**
     * Returns the label of the yes button.
     *
     * @return the label
     */
    String getYesText();

    /**
     * Returns the label of the no button.
     *
     * @return the label
     */
    String getNoText();

    /**
     * Returns the tooltip of the yes button.
     *
     * @return the tooltip
     */
    String getYesTooltip();

    /**
     * Returns the tooltip of the no button.
     *
     * @return the tooltip
     */
    String getNoTooltip();

    /**
     * Returns the width of the yes button.
     *
     * @return the width, in pixels
     */
    int getYesWidth();

    /**
     * Returns the width of the no button.
     *
     * @return the width, in pixels
     */
    int getNoWidth();

    /**
     * Sets the width of the yes button.
     *
     * @param yesWidth the width, in pixels
     */
    void setYesWidth(int yesWidth);

    /**
     * Sets the width of the no button.
     *
     * @param noWidth the width, in pixels
     */
    void setNoWidth(int noWidth);
}
