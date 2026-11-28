package fr.maxlego08.menu.hooks.packetevents.feature;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.saved.InventoriesPlayer;
import fr.maxlego08.menu.api.menu.view.MenuView;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * {@code zmenu:packet_event}: the real items stay in the player inventory on the server and the client is shown an
 * empty one, through {@link HiddenInventoryFeature}.
 */
public final class PacketClearInventoryMode implements ClearInventoryMode {

    public static final Key KEY = ZMenuKeys.key("packet_event");

    private final HiddenInventoryFeature feature;

    public PacketClearInventoryMode(@NotNull HiddenInventoryFeature feature) {
        this.feature = feature;
    }

    /**
     * @return true when a view hides the player inventory with packets
     */
    public static boolean isUsedBy(@NotNull MenuView view) {
        return view.getClearInventoryMode() instanceof PacketClearInventoryMode;
    }

    @Override
    public @NotNull Key key() {
        return KEY;
    }

    @Override
    public boolean storesInventory() {
        return false;
    }

    @Override
    public void hideSlot(@NotNull Player player, int slot) {
        this.feature.showLater(player, slot, new ItemStack(Material.AIR));
    }

    @Override
    public void clearButtonSlot(@NotNull Player player, int slot) {
        this.feature.showNow(player, slot, new ItemStack(Material.AIR));
    }

    @Override
    public void restore(@NotNull Player player, @NotNull InventoriesPlayer inventories) {
        this.feature.reveal(player);
        inventories.clearInventorie(player.getUniqueId());
    }
}
