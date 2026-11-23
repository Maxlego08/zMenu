package fr.maxlego08.menu.api.inventory.dialog;

import fr.maxlego08.menu.api.utils.record.dialogs.ActionButtonRecord;

public interface ConfirmationDialogInventory extends DialogInventory {

    ActionButtonRecord getYesActionButtonRecord();
    ActionButtonRecord getNoActionButtonRecord();

    void setYesText(String yesText);

    void setNoText(String noText);

    void setYesTooltip(String yesTooltip);

    void setNoTooltip(String noTooltip);

    String getYesText();

    String getNoText();

    String getYesTooltip();

    String getNoTooltip();

    int getYesWidth();

    int getNoWidth();

    void setYesWidth(int yesWidth);

    void setNoWidth(int noWidth);
}
