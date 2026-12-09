package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.item.dupe.RemovalSource;
import net.kyori.adventure.key.Key;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Called when zMenu removed a menu item a player used or moved outside its menu: a copy that escaped a menu. The item
 * is already removed. Cancelling the event only skips the {@code anti-dupe-actions} of {@code config.yml}.
 *
 * <p>Not called for zMenu's own clean-up (a menu removing its buttons when it closes, menu items left by a crash), nor
 * for a click on a button of the menu the player has open, which is only cancelled.</p>
 *
 * @since 1.2.0.0
 */
public class MenuItemRemovedEvent extends CancelledMenuEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final ItemStack itemStack;
    private final RemovalSource source;
    private final Location location;
    private final Key menu;

    /**
     * Creates the event.
     *
     * @param player    the player the item was found on or near
     * @param itemStack the removed item
     * @param source    where the item was found
     * @param location  where the item was removed
     * @param menu      the menu the item comes from, or {@code null} if unknown
     */
    public MenuItemRemovedEvent(@NotNull Player player, @NotNull ItemStack itemStack, @NotNull RemovalSource source,
                                @NotNull Location location, @Nullable Key menu) {
        this.player = player;
        this.itemStack = itemStack;
        this.source = source;
        this.location = location;
        this.menu = menu;
    }

    /**
     * Returns the player the item was found on or near.
     *
     * @return the player
     */
    @Contract(pure = true)
    public @NotNull Player getPlayer() {
        return this.player;
    }

    /**
     * Returns the removed item.
     *
     * @return a copy of the removed item
     */
    @Contract(pure = true)
    public @NotNull ItemStack getItemStack() {
        return this.itemStack.clone();
    }

    /**
     * Returns where the item was found.
     *
     * @return the removal source
     */
    @Contract(pure = true)
    public @NotNull RemovalSource getSource() {
        return this.source;
    }

    /**
     * Returns where the item was removed.
     *
     * @return a copy of the location
     */
    @Contract(pure = true)
    public @NotNull Location getLocation() {
        return this.location.clone();
    }

    /**
     * Returns the menu the item comes from.
     *
     * @return the menu the item comes from, when zMenu still knows it (not after a restart, nor an hour after that menu
     * was last opened)
     */
    @Contract(pure = true)
    public @Nullable Key getMenu() {
        return this.menu;
    }

    /**
     * Returns the handler list of this event, as required by Bukkit.
     *
     * @return the handler list
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
