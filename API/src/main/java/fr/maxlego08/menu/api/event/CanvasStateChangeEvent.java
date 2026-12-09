package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.dialog.handler.CanvasChange;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Called before a widget or a {@code canvas-*} action changes a value of the canvas state, before the change
 * handlers. Cancelled, the value stays as it was, no {@code on-change} action runs, and a widget draws the dialog
 * again. A value a plugin sets with {@link fr.maxlego08.menu.api.dialog.canvas.CanvasStateService#set} calls nothing,
 * so a listener that writes state cannot loop.
 *
 * @since 1.2.0.0
 */
public class CanvasStateChangeEvent extends CancelledMenuEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final CanvasChange change;

    /**
     * Creates the event.
     *
     * @param change the pending change of the canvas state
     */
    public CanvasStateChangeEvent(@NotNull CanvasChange change) {
        this.change = change;
    }

    /**
     * Returns the pending change.
     *
     * @return the change: dialog, element, key, previous and new value
     */
    @Contract(pure = true)
    public @NotNull CanvasChange getChange() {
        return this.change;
    }

    /**
     * Returns the player whose canvas state changes.
     *
     * @return the player
     */
    @Contract(pure = true)
    public @NotNull Player getPlayer() {
        return this.change.player();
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
