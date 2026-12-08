package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.dialog.handler.DialogResponse;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Called when a player clicks a button of a zMenu dialog that runs zMenu actions ({@code custom-click}), once the
 * values of its inputs are read and checked, before the response handlers. Cancelled, the actions of the button do not
 * run; the dialog's {@code after-action} still applies. It adds to Paper's {@code PlayerCustomClickEvent} the zMenu
 * dialog, the button, the values of the inputs and the open data.
 *
 * @since 1.2.0.0
 */
public class DialogResponseEvent extends CancelledMenuEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final DialogResponse response;

    public DialogResponseEvent(@NotNull DialogResponse response) {
        this.response = response;
    }

    /**
     * @return the answer: dialog, button, inputs, open data
     */
    @Contract(pure = true)
    public @NotNull DialogResponse getResponse() {
        return this.response;
    }

    @Contract(pure = true)
    public @NotNull Player getPlayer() {
        return this.response.player();
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
