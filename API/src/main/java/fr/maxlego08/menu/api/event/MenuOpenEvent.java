package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenCause;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Called before a menu (chest menu, dialog or Bedrock form) is opened. Listeners may change the request (page,
 * history, even the menu) or cancel it. A page change is an opening with {@link OpenCause#PAGE}.
 *
 * @since 1.2.0.0 (was {@code PlayerOpenInventoryEvent})
 */
public class MenuOpenEvent extends CancelledMenuEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private MenuOpenRequest request;

    /**
     * Creates the event.
     *
     * @param request the opening request
     */
    public MenuOpenEvent(@NotNull MenuOpenRequest request) {
        this.request = Objects.requireNonNull(request, "request");
    }

    /**
     * Returns the request, including changes made by earlier listeners.
     *
     * @return the request as it will be opened
     */
    @Contract(pure = true)
    public @NotNull MenuOpenRequest getRequest() {
        return this.request;
    }

    /**
     * Replaces the request to open.
     *
     * @param request the request to open instead; it must be for the same player
     * @throws IllegalArgumentException if the request is for another player
     */
    public void setRequest(@NotNull MenuOpenRequest request) {
        if (request.player() != this.request.player()) throw new IllegalArgumentException("the request must stay for the same player");
        this.request = request;
    }

    /**
     * Returns the player the menu opens for.
     *
     * @return the player
     */
    @Contract(pure = true)
    public @NotNull Player getPlayer() {
        return this.request.player();
    }

    /**
     * Returns the menu about to open.
     *
     * @return the menu
     */
    @Contract(pure = true)
    public @NotNull Menu getMenu() {
        return this.request.menu();
    }

    /**
     * Returns the page about to open.
     *
     * @return the page
     */
    @Contract(pure = true)
    public int getPage() {
        return this.request.page();
    }

    /**
     * Changes the page to open.
     *
     * @param page the page
     */
    public void setPage(int page) {
        this.request = this.request.withPage(page);
    }

    /**
     * Returns the menu history the opening uses.
     *
     * @return the history
     */
    @Contract(pure = true)
    public @NotNull MenuHistory getHistory() {
        return this.request.history();
    }

    /**
     * Changes the menu history the opening uses.
     *
     * @param history the history
     */
    public void setHistory(@NotNull MenuHistory history) {
        this.request = this.request.withHistory(history);
    }

    /**
     * Returns why the menu opens.
     *
     * @return the open cause
     */
    @Contract(pure = true)
    public @NotNull OpenCause getCause() {
        return this.request.cause();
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
