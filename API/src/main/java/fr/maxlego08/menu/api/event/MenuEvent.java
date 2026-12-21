package fr.maxlego08.menu.api.event;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Base class of every zMenu event; all of them share a single {@link HandlerList}.
 */
@SuppressWarnings("unused")
public class MenuEvent extends Event {

    private final static HandlerList handlers = new HandlerList();

    /**
     * Creates a synchronous event.
     */
    public MenuEvent() {
        super();
    }

    /**
     * Creates an event that may be fired off the main thread.
     *
     * @param isAsync true if the event is fired asynchronously
     */
    public MenuEvent(boolean isAsync) {
        super(isAsync);
    }

    /**
     * Returns the handler list shared by all zMenu events, as required by Bukkit.
     *
     * @return the handler list
     */
    public static HandlerList getHandlerList() {
        return handlers;
    }

    /**
     * @return the handlers
     */
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    /**
     * Fires this event through the Bukkit plugin manager.
     */
    public void call() {
        Bukkit.getPluginManager().callEvent(this);
    }

}
