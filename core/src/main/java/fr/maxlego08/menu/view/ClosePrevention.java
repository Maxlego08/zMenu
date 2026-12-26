package fr.maxlego08.menu.view;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Whether a menu with {@code prevent-close} is shown again to a player who closed its window. It never traps them: a
 * menu told to close stays closed, and so does one closed over and over, as by a client that closes every window by
 * itself. Only used on the player's thread, except {@link #allowClose()}.
 */
final class ClosePrevention {

    static final int MAX_CLOSES = 10;
    static final long PERIOD_MILLIS = 5000L;

    private final Deque<Long> closes = new ArrayDeque<>();
    private volatile boolean closeAllowed;

    /**
     * Lets the next close through, whatever closes the window.
     */
    void allowClose() {
        this.closeAllowed = true;
    }

    boolean isCloseAllowed() {
        return this.closeAllowed;
    }

    /**
     * Counts a close of the window by the player.
     *
     * @param now the time, in milliseconds
     * @return true to show the menu again, false to let it close
     */
    boolean onPlayerClose(long now) {
        if (this.closeAllowed) return false;
        while (!this.closes.isEmpty() && now - this.closes.peekFirst() >= PERIOD_MILLIS) this.closes.removeFirst();
        this.closes.addLast(now);
        return this.closes.size() <= MAX_CLOSES;
    }
}
