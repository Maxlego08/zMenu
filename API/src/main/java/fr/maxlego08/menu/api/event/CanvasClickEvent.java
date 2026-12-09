package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.dialog.handler.CanvasClick;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Called when a player clicks an element of a dialog canvas (a button, an item, the second click of a confirm),
 * before the click handlers and the YAML actions of the element. Cancelled, nothing else runs and the dialog is not
 * drawn again.
 *
 * @since 1.2.0.0
 */
public class CanvasClickEvent extends CancelledMenuEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final CanvasClick click;

    /**
     * Creates the event.
     *
     * @param click the click on the canvas element
     */
    public CanvasClickEvent(@NotNull CanvasClick click) {
        this.click = click;
    }

    /**
     * Returns the click.
     *
     * @return the click: dialog, element, list entry, open data
     */
    @Contract(pure = true)
    public @NotNull CanvasClick getClick() {
        return this.click;
    }

    /**
     * Returns the player who clicked.
     *
     * @return the player
     */
    @Contract(pure = true)
    public @NotNull Player getPlayer() {
        return this.click.player();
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
