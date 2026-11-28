package fr.maxlego08.menu.api.menu.option;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.menu.saved.InventoriesPlayer;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * How a menu with {@code clear-inventory: true} empties the player inventory while it is open, chosen by the menu's
 * {@code clear-inventory-type} and registered in {@link fr.maxlego08.menu.api.registry.Registries#CLEAR_INVENTORY_MODE}.
 *
 * <p>{@link #DEFAULT} ({@code zmenu:default}) takes the items out and stores them, on disk too, until the menu closes.
 * The PacketEvents hook adds {@code zmenu:packet_event}, which leaves them on the server and hides them from the
 * client. A menu naming a mode nobody registered uses {@link #DEFAULT}.</p>
 */
public interface ClearInventoryMode extends Keyed {

    /**
     * The mode menus use unless they name another.
     */
    ClearInventoryMode DEFAULT = new DefaultClearInventoryMode();

    /**
     * Whether the items are taken out of the player inventory and stored while the menu is open. When they are, the
     * items the player put in the inventory meanwhile are given back with them; when they are only hidden, the real
     * inventory never changed.
     */
    boolean storesInventory();

    /**
     * Empties a slot of the player inventory, when the inventory is stored or cleared as the menu opens.
     */
    void hideSlot(@NotNull Player player, int slot);

    /**
     * Empties a slot of the player inventory that showed a button, when the menu no longer shows it.
     */
    void clearButtonSlot(@NotNull Player player, int slot);

    /**
     * Gives the player inventory back, when the menu closes.
     */
    void restore(@NotNull Player player, @NotNull InventoriesPlayer inventories);

    /**
     * @return the key of a mode written in a menu file: {@code packet_event} is {@code zmenu:packet_event}, case ignored
     */
    static @NotNull Key parseKey(@NotNull String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        return lower.indexOf(':') >= 0 ? Key.key(lower) : ZMenuKeys.key(lower);
    }
}
