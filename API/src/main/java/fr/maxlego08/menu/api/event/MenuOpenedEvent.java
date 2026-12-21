package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.menu.view.MenuView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Called once a chest-like menu is shown to the player, after its items are placed, for synchronous and asynchronous
 * openings alike.
 *
 * @since 1.2.0.0
 */
public class MenuOpenedEvent extends MenuEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final MenuView view;

    /**
     * Creates the event.
     *
     * @param view the view that was opened
     */
    public MenuOpenedEvent(@NotNull MenuView view) {
        this.view = view;
    }

    /**
     * Returns the view that was opened.
     *
     * @return the view
     */
    @Contract(pure = true)
    public @NotNull MenuView getView() {
        return this.view;
    }

    /**
     * Returns the player viewing the menu.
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
