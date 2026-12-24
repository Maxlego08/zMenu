package fr.maxlego08.menu.api.item.click;

import fr.maxlego08.menu.api.menu.Menu;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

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
    boolean give(@NotNull Player player, @NotNull Menu menu);

    /**
     * Finds the menu an item was made for, by its tag or the id of its custom item. An item only recognised by its look
     * has none yet.
     *
     * @param itemStack an item
     * @return the menu, when it is loaded
     */
    @NotNull Optional<Menu> find(@NotNull ItemStack itemStack);
}
