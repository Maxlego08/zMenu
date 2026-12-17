package fr.maxlego08.menu.nms.v1_21_R3.inventory.hidden;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.inventory.hidden.HiddenClearInventoryMode;
import fr.maxlego08.menu.inventory.hidden.HiddenInventory;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

/**
 * {@code zmenu:nms} ({@code clear-inventory-type: nms}): the real items stay in the player inventory on the server and
 * the client is shown an empty one, through zMenu's own packet handler. Needs no other plugin.
 */
public final class NmsClearInventoryMode extends HiddenClearInventoryMode {

    public static final Key KEY = ZMenuKeys.key("nms");

    NmsClearInventoryMode(@NotNull HiddenInventory<?> hiddenInventory) {
        super(KEY, hiddenInventory);
    }
}
