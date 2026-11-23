package fr.maxlego08.menu.api.inventory.dialog;

public interface NoticeDialogInventory extends DialogInventory {

    String getLabel();

    void setLabel(String label);

    String getLabelTooltip();

    void setLabelTooltip(String labelTooltip);

    int getLabelWidth();

    void setLabelWidth(int labelWidth);

}
