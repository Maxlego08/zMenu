package fr.maxlego08.menu.api.dialog.inventory;

import fr.maxlego08.menu.api.dialog.option.ActionButtonRecord;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public interface ServerLinksDialogInventory extends DialogInventory {

    void setExitActionButton(ActionButtonRecord actionButtonRecord);

    ActionButtonRecord getExitActionButton(@NotNull Player player);

    ActionButtonRecord getExitActionButton();

}
