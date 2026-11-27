package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenCause;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Called before a menu (chest menu, dialog or Bedrock form) is opened. Listeners may change the request (page,
 * history, even the menu) or cancel it.
 */
public class PlayerOpenInventoryEvent extends CancelledMenuEvent {

    private MenuOpenRequest request;

    public PlayerOpenInventoryEvent(@NotNull MenuOpenRequest request) {
        this.request = Objects.requireNonNull(request, "request");
    }

    /**
     * @return the request as it will be opened
     */
    @Contract(pure = true)
    public @NotNull MenuOpenRequest getRequest() {
        return this.request;
    }

    /**
     * @param request the request to open instead; it must be for the same player
     */
    public void setRequest(@NotNull MenuOpenRequest request) {
        if (request.player() != this.request.player()) throw new IllegalArgumentException("the request must stay for the same player");
        this.request = request;
    }

    @Contract(pure = true)
    public @NotNull Player getPlayer() {
        return this.request.player();
    }

    @Contract(pure = true)
    public @NotNull Menu getInventory() {
        return this.request.menu();
    }

    @Contract(pure = true)
    public int getPage() {
        return this.request.page();
    }

    public void setPage(int page) {
        this.request = this.request.withPage(page);
    }

    @Contract(pure = true)
    public @NotNull MenuHistory getHistory() {
        return this.request.history();
    }

    public void setHistory(@NotNull MenuHistory history) {
        this.request = this.request.withHistory(history);
    }

    @Contract(pure = true)
    public @NotNull OpenCause getCause() {
        return this.request.cause();
    }
}
