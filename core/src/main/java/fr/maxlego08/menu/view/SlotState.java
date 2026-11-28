package fr.maxlego08.menu.view;

import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.scheduler.MenuTask;
import org.jetbrains.annotations.Nullable;

/**
 * What a view keeps for one of its slots, in the menu or in the player inventory: the button shown there, its refresh
 * timer and the text last sent. Read and written from the player's thread and from timers.
 */
final class SlotState {

    private volatile @Nullable Button button;
    private volatile @Nullable MenuTask timer;
    private volatile @Nullable RenderedMeta renderedMeta;

    @Nullable Button button() {
        return this.button;
    }

    void button(@Nullable Button button) {
        this.button = button;
    }

    /**
     * Sets the refresh timer of the slot, cancelling the one it had.
     */
    synchronized void replaceTimer(@Nullable MenuTask timer) {
        MenuTask previous = this.timer;
        this.timer = timer;
        if (previous != null && previous != timer) previous.cancel();
    }

    synchronized void cancelTimer() {
        this.replaceTimer(null);
    }

    @Nullable RenderedMeta renderedMeta() {
        return this.renderedMeta;
    }

    void renderedMeta(@Nullable RenderedMeta renderedMeta) {
        this.renderedMeta = renderedMeta;
    }

    /**
     * Stops the refresh of the slot and forgets its text, before the button is built again; the button stays.
     */
    void reset() {
        this.cancelTimer();
        this.renderedMeta = null;
    }
}
