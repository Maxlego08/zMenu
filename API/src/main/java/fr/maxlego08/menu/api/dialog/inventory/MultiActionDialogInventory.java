package fr.maxlego08.menu.api.dialog.inventory;

import fr.maxlego08.menu.api.dialog.option.ActionButtonRecord;
import org.bukkit.entity.Player;

import java.util.List;

public interface MultiActionDialogInventory extends DialogInventory {

    List<ActionButtonRecord> getActionButtons(Player player);

    List<ActionButtonRecord> getActionButtons();

    void addActionButton(ActionButtonRecord actionButton);

    int getNumberOfColumns();

    void setNumberOfColumns(int numberOfColumns);

}
