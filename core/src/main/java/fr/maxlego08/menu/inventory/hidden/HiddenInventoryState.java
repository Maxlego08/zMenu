package fr.maxlego08.menu.inventory.hidden;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * What one player is shown in place of their real inventory while a menu hides it: the item of every hidden slot
 * (air for an emptied slot, the button for a slot showing one), by player inventory slot.
 *
 * <p>Shared by the server thread, which hides and shows slots, and the network thread, which rewrites every outgoing
 * packet from it, so every method is safe to call from both. {@code I} is the item type of the packets: PacketEvents
 * or Minecraft items.</p>
 *
 * @param <I> the item type of the packets
 */
public final class HiddenInventoryState<I> {

    private final Map<Integer, I> hiddenSlots = new ConcurrentHashMap<>();
    private final Map<Integer, I> hiddenSlotsView = Collections.unmodifiableMap(this.hiddenSlots);
    private final Map<Integer, Integer> topSizes = new ConcurrentHashMap<>();
    private final AtomicBoolean resyncQueued = new AtomicBoolean();
    private volatile Map<Integer, I> pendingSlots;

    /**
     * Shows {@code item} in place of the real content of {@code slot}, in every packet sent from now on.
     */
    public void hide(int slot, @NotNull I item) {
        this.hiddenSlots.put(slot, item);
    }

    /**
     * Hides the slot like {@link #hide} and keeps it to be sent once the menu is open, replacing what was kept for that
     * slot. Starts the opening when none is in progress.
     */
    public synchronized void hideLater(int slot, @NotNull I item) {
        this.hiddenSlots.put(slot, item);
        Map<Integer, I> pending = this.pendingSlots;
        if (pending == null) {
            pending = new ConcurrentHashMap<>();
            this.pendingSlots = pending;
        }
        pending.put(slot, item);
    }

    /**
     * @return the item shown in place of the slot, or null when the slot is not hidden
     */
    public @Nullable I hidden(int slot) {
        return this.hiddenSlots.get(slot);
    }

    /**
     * @return whether at least one slot is hidden
     */
    public boolean isHiding() {
        return !this.hiddenSlots.isEmpty();
    }

    /**
     * @return the hidden slots, by player inventory slot, as a read-only view
     */
    public @NotNull Map<Integer, I> hiddenSlots() {
        return this.hiddenSlotsView;
    }

    /**
     * Shows every slot as it really is again, for packets sent from now on. The window sizes are kept.
     */
    public void clearHiddenSlots() {
        this.hiddenSlots.clear();
    }

    /**
     * Remembers the size of the top inventory of a window, read from its full content packet.
     */
    public void rememberTopSize(int windowId, int topSize) {
        this.topSizes.put(windowId, topSize);
    }

    /**
     * @return the size of the top inventory of the window, or null when no content packet of it was seen
     */
    public @Nullable Integer topSize(int windowId) {
        return this.topSizes.get(windowId);
    }

    /**
     * @return whether a menu is opening: slots hidden with {@link #hideLater} wait for {@link #drainPending}
     */
    public boolean isOpening() {
        return this.pendingSlots != null;
    }

    /**
     * Ends the opening and returns the slots kept to be sent, by player inventory slot; empty when none was kept.
     */
    public synchronized @NotNull Map<Integer, I> drainPending() {
        Map<Integer, I> pending = this.pendingSlots;
        this.pendingSlots = null;
        return pending == null ? Map.of() : pending;
    }

    /**
     * Ends the opening without sending what was kept. The slots stay hidden.
     */
    public synchronized void clearPending() {
        this.pendingSlots = null;
    }

    /**
     * @return whether this call queued the resync of the inventory, false when one is queued already
     */
    public boolean queueResync() {
        return this.resyncQueued.compareAndSet(false, true);
    }

    /**
     * Allows the next {@link #queueResync} to queue one again.
     */
    public void resyncDone() {
        this.resyncQueued.set(false);
    }

    /**
     * Forgets everything: hidden slots, window sizes and the opening in progress. Used when the menus give the
     * inventory back, on respawn and when the player leaves.
     */
    public synchronized void clear() {
        this.hiddenSlots.clear();
        this.topSizes.clear();
        this.pendingSlots = null;
    }
}
