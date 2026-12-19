package fr.maxlego08.menu.api.menu.option;

import fr.maxlego08.menu.api.ZMenuKeys;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * How a menu with {@code clear-inventory: true} empties the player inventory while it is open, chosen by the menu's
 * {@code clear-inventory-type} and registered in {@link fr.maxlego08.menu.api.registry.Registries#CLEAR_INVENTORY_MODE}.
 *
 * <p>A mode only decides how the slots look. Taking the items out, keeping them and giving them back is done by
 * {@link fr.maxlego08.menu.api.menu.saved.ClearedInventoryService}, the same way for every mode.</p>
 *
 * <p>{@link #DEFAULT} ({@code zmenu:default}) takes the items out until the menu closes. {@code zmenu:nms}, the
 * recommended one, leaves them on the server and hides them from the client with zMenu's own packet handler, so nothing
 * has to be given back; it is registered on every supported server unless its packets cannot be read. The PacketEvents hook adds
 * {@code zmenu:packet_event}, which does the same through PacketEvents. A menu naming a mode nobody registered uses
 * {@link #DEFAULT}.</p>
 */
public interface ClearInventoryMode extends Keyed {

    /**
     * The mode menus use unless they name another.
     */
    ClearInventoryMode DEFAULT = new DefaultClearInventoryMode();

    /**
     * Whether the items are taken out of the player inventory while the menu is open. When they are, zMenu keeps them
     * and gives them back with the items the player got meanwhile; when they are only hidden, the real inventory never
     * changes.
     *
     * @return true when the items are taken out, false when they are only hidden
     */
    boolean storesInventory();

    /**
     * Shows a slot of the player inventory as empty, after its item was taken out (when {@link #storesInventory()}) or
     * in place of it.
     *
     * @param player the player
     * @param slot   the slot of the player inventory
     */
    void hideSlot(@NotNull Player player, int slot);

    /**
     * Shows a slot that showed a button as empty, when the menu no longer shows it. Buttons written in the real
     * inventory are removed by zMenu itself; this is for modes that only show them.
     *
     * @param player the player
     * @param slot   the slot of the player inventory
     */
    void clearButtonSlot(@NotNull Player player, int slot);

    /**
     * Shows the real inventory again, after zMenu gave it back.
     *
     * @param player the player
     * @since 1.2.0.0
     */
    void reveal(@NotNull Player player);

    /**
     * Reads the key of a mode written in a menu file; a value without namespace is in zMenu's.
     *
     * @param value the value of {@code clear-inventory-type}
     * @return the key of a mode written in a menu file: {@code packet_event} (or {@code packet-event}) is {@code zmenu:packet_event}, case ignored
     */
    static @NotNull Key parseKey(@NotNull String value) {
        String lower = value.trim().toLowerCase(Locale.ROOT);
        int separator = lower.indexOf(':');
        return separator >= 0 ? Key.key(lower.substring(0, separator), lower.substring(separator + 1).replace('-', '_')) : ZMenuKeys.key(lower.replace('-', '_'));
    }
}
