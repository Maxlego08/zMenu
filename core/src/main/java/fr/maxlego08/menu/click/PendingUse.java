package fr.maxlego08.menu.click;

import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One use of an item that opens a menu, pending until the player sees the menu. It is taken once the menu accepted the
 * player, just before their inventory is emptied, then kept when the menu is shown or given back when it is not. An item
 * without a limit has nothing to take. Only used on the thread of the player, and each step is done once whatever calls
 * it again.
 *
 * @see PendingUses
 */
public final class PendingUse {

    private enum State {
        OFFERED, TAKEN, SHOWN, GIVEN_BACK
    }

    private final PendingUses pendingUses;
    private final Player player;
    private final EquipmentSlot hand;
    private final @Nullable SpentUse.Limited limited;
    private final Runnable lastUse;
    private volatile State state = State.OFFERED;
    private @Nullable SpentUse spent;

    /**
     * @param limited the item, or null when it has no limit: it then only tells whether a menu was opened with it
     * @param lastUse run once the menu is shown, when it was the last use of the item
     */
    PendingUse(@NotNull PendingUses pendingUses, @NotNull Player player, @NotNull EquipmentSlot hand, @Nullable SpentUse.Limited limited, @NotNull Runnable lastUse) {
        this.pendingUses = pendingUses;
        this.player = player;
        this.hand = hand;
        this.limited = limited;
        this.lastUse = lastUse;
    }

    @NotNull Player player() {
        return this.player;
    }

    /**
     * Takes the use.
     *
     * @return false when the menu must not open: the hand does not hold the item any more
     */
    public boolean take() {
        if (this.state != State.OFFERED) return this.state != State.GIVEN_BACK;
        if (this.limited != null) {
            this.spent = SpentUse.take(this.limited, this.player, this.hand);
            if (this.spent == null) return false;
            this.pendingUses.waiting(this);
        }
        this.state = State.TAKEN;
        return true;
    }

    /**
     * Keeps the use: the player sees the menu.
     */
    public void shown() {
        if (this.state != State.TAKEN) return;
        this.state = State.SHOWN;
        this.pendingUses.done(this);
    }

    /**
     * Runs the actions of the last use, once everything else about the opening is done.
     */
    public void runLastUse() {
        if (this.state != State.SHOWN || this.spent == null || !this.spent.isLast()) return;
        this.spent = null;
        this.lastUse.run();
    }

    /**
     * Gives the use back: the menu is not shown. Called after the player got back their emptied inventory.
     */
    public void giveBack() {
        if (this.state != State.TAKEN) return;
        this.state = State.GIVEN_BACK;
        this.pendingUses.done(this);
        if (this.spent != null) this.spent.giveBack(this.pendingUses::keep);
    }

    /**
     * @return whether a menu was opened, or is about to be
     */
    public boolean isTaken() {
        return this.state == State.TAKEN || this.state == State.SHOWN;
    }
}
