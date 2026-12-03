package fr.maxlego08.menu.inventory.hidden;

import fr.maxlego08.menu.api.MenuPlugin;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hides the player inventory of the players whose menu uses a hiding {@link HiddenClearInventoryMode}: the real items
 * stay on the server, the client is shown air or the buttons of the menu instead.
 *
 * <p>Keeps one {@link HiddenInventoryState} per player and the rules every packet hook shares: slots shown while the
 * menu opens are sent one tick after it opened, a click is followed by a full resync on the next tick (the server only
 * sends back the slots it thinks the client has wrong, and the slots shown here are not in its own record), and
 * revealing forgets everything before the resync. A hook only converts items, sends one slot, and rewrites its
 * outgoing packets with {@link HiddenInventoryRewriter} from {@link #state(UUID)}.</p>
 *
 * @param <I> the item type of the packets
 */
public abstract class HiddenInventory<I> {

    private final MenuPlugin plugin;
    private final Map<UUID, HiddenInventoryState<I>> states = new ConcurrentHashMap<>();

    protected HiddenInventory(@NotNull MenuPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * @return the packet item of a non-empty item
     */
    protected abstract @NotNull I toPacketItem(@NotNull ItemStack itemStack);

    /**
     * @return the packet item of an empty slot
     */
    protected abstract @NotNull I emptyItem();

    /**
     * Sends one player inventory slot to the client, past the rewriting of outgoing packets.
     */
    protected abstract void sendSlot(@NotNull Player player, int slot, @NotNull I item);

    /**
     * @return the state of the player, or null when nothing was ever hidden for them
     */
    public @Nullable HiddenInventoryState<I> state(@NotNull UUID playerUniqueId) {
        return this.states.get(playerUniqueId);
    }

    private HiddenInventoryState<I> getOrCreate(UUID playerUniqueId) {
        return this.states.computeIfAbsent(playerUniqueId, uuid -> new HiddenInventoryState<>());
    }

    private I convert(@Nullable ItemStack itemStack) {
        return itemStack == null || itemStack.isEmpty() ? this.emptyItem() : this.toPacketItem(itemStack);
    }

    /**
     * Shows the item in the slot now.
     */
    public void showNow(@NotNull Player player, int slot, @Nullable ItemStack itemStack) {
        I item = this.convert(itemStack);
        this.getOrCreate(player.getUniqueId()).hide(slot, item);
        this.sendSlot(player, slot, item);
    }

    /**
     * Shows the item in the slot once the menu that is opening is open.
     */
    public void showLater(@NotNull Player player, int slot, @Nullable ItemStack itemStack) {
        this.getOrCreate(player.getUniqueId()).hideLater(slot, this.convert(itemStack));
    }

    /**
     * Shows the item now, or replaces the slot kept for the opening when the menu is not open yet.
     */
    public void update(@NotNull Player player, int slot, @Nullable ItemStack itemStack) {
        HiddenInventoryState<I> state = this.getOrCreate(player.getUniqueId());
        if (state.isOpening()) {
            state.hideLater(slot, this.convert(itemStack));
        } else {
            this.showNow(player, slot, itemStack);
        }
    }

    /**
     * A menu is about to open: what the previous one kept for its opening is dropped, and the slots stop being hidden
     * when the new menu does not hide the inventory.
     */
    public void onMenuPreOpen(@NotNull Player player, boolean hidesInventory) {
        HiddenInventoryState<I> state = this.state(player.getUniqueId());
        if (state == null) return;
        state.clearPending();
        if (!hidesInventory) state.clearHiddenSlots();
    }

    /**
     * The menu is open: the slots kept during the opening are sent on the next tick, after the window content.
     */
    public void onMenuPostOpen(@NotNull Player player) {
        HiddenInventoryState<I> state = this.state(player.getUniqueId());
        if (state == null || !state.isOpening()) return;

        UUID playerUniqueId = player.getUniqueId();
        this.plugin.getScheduler().runAtEntityLater(player, () -> {
            HiddenInventoryState<I> current = this.state(playerUniqueId);
            if (current == null) return;
            for (Map.Entry<Integer, I> entry : current.drainPending().entrySet()) {
                this.sendSlot(player, entry.getKey(), entry.getValue());
            }
        }, 1);
    }

    /**
     * A click in a window, from the network thread: the client predicted it (a shift-click moves the item, a fast
     * second click puts it on the cursor) and zMenu cancels it, but the shown slots are not in the server's record of
     * what the client sees, so they stay as the client predicted. The whole inventory is sent again on the next tick,
     * after the server handled the click, and rewritten like any other resync. Several clicks in a tick send it once.
     */
    public void onClickWindow(@NotNull Player player) {
        HiddenInventoryState<I> state = this.state(player.getUniqueId());
        if (state == null || !state.isHiding()) return;
        if (!state.queueResync()) return;
        this.plugin.getScheduler().runAtEntityLater(player, () -> {
            state.resyncDone();
            if (player.isOnline()) player.updateInventory();
        }, 1);
    }

    /**
     * Shows the real inventory again.
     */
    public void reveal(@NotNull Player player) {
        HiddenInventoryState<I> state = this.state(player.getUniqueId());
        if (state != null) state.clear();
        player.updateInventory();
    }

    /**
     * The player respawned: the client rebuilt its inventory, nothing is hidden any more.
     */
    public void onRespawn(@NotNull UUID playerUniqueId) {
        HiddenInventoryState<I> state = this.state(playerUniqueId);
        if (state != null) state.clear();
    }

    /**
     * The player left.
     */
    public void forget(@NotNull UUID playerUniqueId) {
        this.states.remove(playerUniqueId);
    }
}
