package fr.maxlego08.menu.api.menu.saved;

import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Empties the player inventory for {@code clear-inventory} menus and gives it back, without ever losing or duplicating
 * an item.
 *
 * <p>The items taken out are written in the player's own persistent data in the same tick, so they are saved with the
 * inventory itself: after a crash the player data holds either the full inventory, or the emptied one with its copy,
 * never one without the other. Giving it back puts the items in their slots, adds the items the player got in the
 * meantime, and keeps what does not fit as pending items, given back as soon as there is room.</p>
 *
 * <p>Every method must be called on the player's thread.</p>
 *
 * @since 1.2.0.0
 */
public interface ClearedInventoryService {

    /**
     * Empties the inventory with a mode. Nothing happens when it is already emptied by the same mode; an inventory
     * emptied by another mode is given back first.
     *
     * @param player the player
     * @param mode   how the inventory is emptied
     */
    void enter(@NotNull Player player, @NotNull ClearInventoryMode mode);

    /**
     * Gives the inventory back. Items marked as menu items are removed first. Does nothing but give the pending items
     * back when the inventory is not emptied.
     *
     * @param player the player
     * @param reason why the inventory is given back
     */
    void leave(@NotNull Player player, @NotNull LeaveReason reason);

    /**
     * Sets aside a real item that is about to be replaced in the player inventory (a menu writing a button over it),
     * to give it back with the inventory. Works whether the inventory is emptied or not: a menu without
     * {@code clear-inventory} sets aside the items its buttons cover the same way, and gives them back when it closes.
     * The caller replaces the item right after, in the same tick.
     *
     * @param player    the player
     * @param slot      the slot the item is in (0-35, 40 for the off-hand), where it is given back when that slot is
     *                  free; -1 to give it back wherever there is room
     * @param itemStack the item set aside
     */
    void stash(@NotNull Player player, int slot, @NotNull ItemStack itemStack);

    /**
     * Returns the emptied inventory of a player.
     *
     * @param player the player
     * @return the emptied inventory of the player, if it is emptied
     */
    @NotNull
    Optional<ClearedInventory> state(@NotNull Player player);

    /**
     * Gives back the pending items that fit in the inventory.
     *
     * @param player the player
     * @return how many stacks are still pending
     */
    int givePending(@NotNull Player player);

    /**
     * Gives back every emptied inventory of the online players, when zMenu disables.
     *
     * @param reason why the inventories are given back
     */
    void leaveAll(@NotNull LeaveReason reason);
}
