package fr.maxlego08.menu.api.dialog.inventory;

/**
 * A dialog of type {@link fr.maxlego08.menu.api.dialog.DialogType#NOTICE}: a single action button.
 */
public interface NoticeDialogInventory extends DialogInventory {

    /**
     * Returns the label of the button.
     *
     * @return the label
     */
    String getLabel();

    /**
     * Sets the label of the button.
     *
     * @param label the label, a MiniMessage text
     */
    void setLabel(String label);

    /**
     * Returns the tooltip of the button.
     *
     * @return the tooltip
     */
    String getLabelTooltip();

    /**
     * Sets the tooltip of the button.
     *
     * @param labelTooltip the tooltip, a MiniMessage text
     */
    void setLabelTooltip(String labelTooltip);

    /**
     * Returns the width of the button.
     *
     * @return the width, in pixels
     */
    int getLabelWidth();

    /**
     * Sets the width of the button.
     *
     * @param labelWidth the width, in pixels
     */
    void setLabelWidth(int labelWidth);

}
