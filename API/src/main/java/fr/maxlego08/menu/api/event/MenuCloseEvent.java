package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.MenuView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Called once when the view of a chest-like menu closes, whatever closed it: the player, another menu replacing it,
 * death or quitting.
 *
 * @since 1.2.0.0
 */
public class MenuCloseEvent extends MenuEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final MenuView view;
    private final CloseReason reason;

    /**
     * Creates the event.
     *
     * @param view   the view that closed
     * @param reason why it closed
     */
    public MenuCloseEvent(@NotNull MenuView view, @NotNull CloseReason reason) {
        this.view = view;
        this.reason = reason;
    }

    /**
     * Returns the view that closed.
     *
     * @return the view
     */
    @Contract(pure = true)
    public @NotNull MenuView getView() {
        return this.view;
    }

    /**
     * Returns why the view closed.
     *
     * @return the close reason
     */
    @Contract(pure = true)
    public @NotNull CloseReason getReason() {
        return this.reason;
    }

    /**
     * Returns the player who was viewing the menu.
     *
     * @return the player
     */
    @Contract(pure = true)
    public @NotNull Player getPlayer() {
        return this.view.getPlayer();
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
