package fr.maxlego08.menu.inventory.hidden;

import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import net.kyori.adventure.key.Key;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * A clear inventory mode that leaves the real items in the player inventory on the server and shows the client an
 * empty one, through a {@link HiddenInventory}.
 */
public class HiddenClearInventoryMode implements ClearInventoryMode {

    private final Key key;
    private final HiddenInventory<?> hiddenInventory;

    public HiddenClearInventoryMode(@NotNull Key key, @NotNull HiddenInventory<?> hiddenInventory) {
        this.key = key;
        this.hiddenInventory = hiddenInventory;
    }

    @Override
    public @NotNull Key key() {
        return this.key;
    }

    @Override
    public boolean storesInventory() {
        return false;
    }

    @Override
    public void hideSlot(@NotNull Player player, int slot) {
        this.hiddenInventory.showLater(player, slot, null);
    }

    @Override
    public void clearButtonSlot(@NotNull Player player, int slot) {
        this.hiddenInventory.showNow(player, slot, null);
    }

    @Override
    public void reveal(@NotNull Player player) {
        this.hiddenInventory.reveal(player);
    }
}
