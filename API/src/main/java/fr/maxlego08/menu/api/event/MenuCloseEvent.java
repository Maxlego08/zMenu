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

    public MenuCloseEvent(@NotNull MenuView view, @NotNull CloseReason reason) {
        this.view = view;
        this.reason = reason;
    }

    @Contract(pure = true)
    public @NotNull MenuView getView() {
        return this.view;
    }

    @Contract(pure = true)
    public @NotNull CloseReason getReason() {
        return this.reason;
    }

    @Contract(pure = true)
    public @NotNull Player getPlayer() {
        return this.view.getPlayer();
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
