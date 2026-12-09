package fr.maxlego08.menu.api.item.dupe;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.OptionalInt;

/**
 * Marks the items zMenu shows, so they can be recognised wherever they end up.
 *
 * <p>An item is marked with an owner: the token of the menu view that shows it ({@code MenuView}), or {@link #NO_OWNER}
 * for items marked by {@link #protectItem(ItemStack)}. A marked item whose view is no longer open is a copy that
 * escaped a menu, and is removed.</p>
 */
public interface DupeManager {

    /**
     * the key to determining where the item comes from
     */
    String KEY = "ZMENU-ITEM";

    /**
     * The owner of an item marked by {@link #protectItem(ItemStack)}: no view.
     *
     * @since 1.2.0.0
     */
    int NO_OWNER = 1;

    /**
     * Marks an item with {@link #NO_OWNER}.
     *
     * @param itemStack the item, changed in place
     * @return the same item
     */
    @NotNull
    ItemStack protectItem(@NotNull ItemStack itemStack);

    /**
     * Marks an item shown by a menu view.
     *
     * @param itemStack the item, changed in place
     * @param owner     the token of the view showing it
     * @return the same item
     * @since 1.2.0.0
     */
    @NotNull
    ItemStack protectItem(@NotNull ItemStack itemStack, int owner);

    /**
     * check if an item is a result of a dupe
     *
     * @param itemStack the item to check
     * @return true if the item is marked, whatever its owner
     */
    boolean isDupeItem(@NotNull ItemStack itemStack);

    /**
     * Returns the token of the view that marked an item.
     *
     * @param itemStack the item to check
     * @return the token of the view that marked it; empty when it is not marked or marked with {@link #NO_OWNER}
     * @since 1.2.0.0
     */
    @NotNull
    OptionalInt getOwner(@NotNull ItemStack itemStack);

}
