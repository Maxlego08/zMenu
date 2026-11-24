package fr.maxlego08.menu.api.dialog.inventory;

public interface NoticeDialogInventory extends DialogInventory {

    String getLabel();

    void setLabel(String label);

    String getLabelTooltip();

    void setLabelTooltip(String labelTooltip);

    int getLabelWidth();

    void setLabelWidth(int labelWidth);

}
