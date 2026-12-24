package fr.maxlego08.menu.api.item.click;

import fr.maxlego08.menu.api.menu.Menu;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.OptionalInt;

/**
 * The items that open a menu ({@code open-with-item}). Get it with {@code MenuPlugin#getClickItemService()} or from the
 * services of Bukkit. Call it on the thread of the player.
 *
 * @see ClickItem
 * @see fr.maxlego08.menu.api.event.ClickItemUseEvent
 * @since 1.2.0.0
 */
public interface ClickItemService {

    /**
     * Builds the item of a loaded menu for a player. It carries a hidden tag (or the id of its custom item), so it keeps
     * opening the menu when its text or its file changes.
     *
     * @param player the player who gets it
     * @param menu   the menu
     * @return the item, or null when the menu is not loaded, opens with no item, or its item cannot be built
     */
    @Nullable ItemStack create(@NotNull Player player, @NotNull Menu menu);

    /**
     * Gives the item of a menu to a player, as {@code /zm giveopenitem} does. What does not fit in the inventory is
     * dropped. A custom item is given with its mechanics, such as its fixed slot.
     *
     * @param player the player
     * @param menu   the menu
     * @return false when there is no item to give, see {@link #create(Player, Menu)}
     */
    default boolean give(@NotNull Player player, @NotNull Menu menu) {
        return this.give(player, menu, 0, 0);
    }

    /**
     * Gives several items of a menu, as {@link #give(Player, Menu)} does.
     *
     * @param player the player
     * @param menu   the menu
     * @param amount how many items, 0 for the amount of its file
     * @param uses   the uses left of each one, at most those of its file, 0 for all of them. An item without a limit keeps none
     * @return false when there is no item to give, see {@link #create(Player, Menu)}
     * @throws IllegalArgumentException if a number is negative
     */
    boolean give(@NotNull Player player, @NotNull Menu menu, int amount, int uses);

    /**
     * Finds the menu an item was made for, by its tag or the id of its custom item. An item only recognised by its look
     * has none yet.
     *
     * @param itemStack an item
     * @return the menu, when it is loaded
     */
    @NotNull Optional<Menu> find(@NotNull ItemStack itemStack);

    /**
     * Returns how many times an item still opens its menu.
     *
     * @param itemStack an item, or a stack: each of its items has this number of uses
     * @return the uses left, empty when the item has no limit or opens no menu
     * @see ClickItem#uses()
     */
    @NotNull OptionalInt usesLeft(@NotNull ItemStack itemStack);

    /**
     * Changes the uses left of an item, and its name and lore when they show them.
     *
     * @param player    the player its name and lore are read for
     * @param itemStack the item, not changed
     * @param uses      the uses left, kept between 1 and those of a new item
     * @return a copy with these uses, the same item when it has no limit
     */
    @NotNull ItemStack withUses(@NotNull Player player, @NotNull ItemStack itemStack, int uses);
}
