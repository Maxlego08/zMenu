package fr.maxlego08.menu.api.menu.option;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.menu.saved.InventoriesPlayer;
import net.kyori.adventure.key.Key;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * {@link ClearInventoryMode#DEFAULT}: the items are taken out, stored, and given back when the menu closes.
 */
final class DefaultClearInventoryMode implements ClearInventoryMode {

    private static final Key KEY = ZMenuKeys.key("default");

    @Override
    public @NotNull Key key() {
        return KEY;
    }

    @Override
    public boolean storesInventory() {
        return true;
    }

    @Override
    public void hideSlot(@NotNull Player player, int slot) {
        player.getInventory().clear(slot);
    }

    @Override
    public void clearButtonSlot(@NotNull Player player, int slot) {
        player.getInventory().clear(slot);
    }

    @Override
    public void restore(@NotNull Player player, @NotNull InventoriesPlayer inventories) {
        inventories.giveInventory(player);
    }
}
