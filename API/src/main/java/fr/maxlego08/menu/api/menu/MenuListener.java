package fr.maxlego08.menu.api.menu;

import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.PlacedItem;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Follows the views of chest-like menus, registered with {@link MenuService#registerInventoryListener(MenuListener)}.
 * Every method runs on the player's thread; the player is {@link MenuView#getPlayer()}.
 *
 * <p>For plugins outside zMenu's own hooks, the Bukkit events {@link fr.maxlego08.menu.api.event.MenuOpenEvent},
 * {@link fr.maxlego08.menu.api.event.MenuOpenedEvent} and {@link fr.maxlego08.menu.api.event.MenuCloseEvent} say the
 * same.</p>
 */
public interface MenuListener {

    /**
     * Called when an item is placed in a view, before it is written to the inventory.
     *
     * @param view     the view
     * @param item     the item placed
     * @param antiDupe whether the item is protected against duplication
     * @return true if the listener showed the item itself and the inventory must not be written
     */
    default boolean onPlaceItem(@NotNull MenuView view, @NotNull PlacedItem item, boolean antiDupe) {
        return false;
    }

    /**
     * Called when the item of a button already placed is replaced after the view opened, for example once a player
     * head texture has been loaded.
     *
     * @param view the view
     * @param item the item, holding its new stack
     * @return true if the listener showed the item itself and the inventory must not be written
     */
    default boolean onUpdateItem(@NotNull MenuView view, @NotNull PlacedItem item) {
        return false;
    }

    /**
     * Called when a slot animation (open, close or idle animation) draws in a slot of the player inventory, before it
     * is written to the inventory.
     *
     * @param view      the view
     * @param slot      the slot of the player inventory (0-8 the hotbar, 9-35 the rest)
     * @param itemStack what the animation draws, null to empty the slot
     * @return true if the listener showed it itself and the inventory must not be written (a mode that only hides the
     * inventory: the real item stays in the slot)
     * @since 1.2.0.0
     */
    default boolean onAnimatePlayerSlot(@NotNull MenuView view, int slot, @Nullable ItemStack itemStack) {
        return false;
    }

    /**
     * Called before the view is built, with the request it opens.
     *
     * @param view    the view being opened
     * @param request the request it opens
     */
    default void onPreOpen(@NotNull MenuView view, @NotNull MenuOpenRequest request) {
    }

    /**
     * Called once the view is shown to the player, for synchronous and asynchronous openings alike.
     *
     * @param view the view shown
     */
    default void onOpened(@NotNull MenuView view) {
    }

    /**
     * Called once when the view closes, whatever closed it; {@link CloseReason#leavesTheMenus()} tells a real leave
     * from a switch to another menu.
     *
     * @param view   the view that closes
     * @param reason why it closes
     */
    default void onClose(@NotNull MenuView view, @NotNull CloseReason reason) {
    }

    /**
     * Called when the player clicks an item of the view, before its handlers run.
     *
     * @param view the view
     * @param item the item clicked
     */
    default void onButtonClick(@NotNull MenuView view, @NotNull PlacedItem item) {
    }

    /**
     * Called when another zMenu menu replaces a view, before the old view closes with {@link CloseReason#SWITCH}.
     *
     * @param from the view replaced
     * @param to   the view that replaces it
     */
    default void onSwitch(@NotNull MenuView from, @NotNull MenuView to) {
    }
}
