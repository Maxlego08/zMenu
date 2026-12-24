package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.menu.saved.ClearedInventoryService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * The {@link PendingUse} of each player whose menu is being opened. A menu is shown one tick after it accepted the player, or later when it
 * is built off their thread: the use is given back to a player who leaves in between, and when the server stops.
 */
public final class PendingUses implements Listener {

    private final Supplier<ClearedInventoryService> clearedInventories;
    private final Map<UUID, PendingUse> offered = new ConcurrentHashMap<>();
    private final Map<UUID, PendingUse> waiting = new ConcurrentHashMap<>();

    public PendingUses(@NotNull Supplier<ClearedInventoryService> clearedInventories) {
        this.clearedInventories = clearedInventories;
    }

    /**
     * Lets what replaces the menu take the use, while the open event is called: a listener may cancel the event and
     * show something else, such as a Bedrock form.
     */
    public void offerDuring(@Nullable PendingUse pendingUse, @NotNull Runnable event) {
        if (pendingUse == null) {
            event.run();
            return;
        }
        UUID uniqueId = pendingUse.player().getUniqueId();
        this.offered.put(uniqueId, pendingUse);
        try {
            event.run();
        } finally {
            this.offered.remove(uniqueId, pendingUse);
        }
    }

    /**
     * @return the use of the menu whose open event is being called for the player, or null
     */
    public @Nullable PendingUse offered(@NotNull Player player) {
        return this.offered.get(player.getUniqueId());
    }

    /**
     * @return whether a use of the player is spent on a menu not shown yet
     */
    boolean isWaiting(@NotNull Player player) {
        return this.waiting.containsKey(player.getUniqueId());
    }

    void waiting(PendingUse pendingUse) {
        this.waiting.put(pendingUse.player().getUniqueId(), pendingUse);
    }

    void done(PendingUse pendingUse) {
        this.waiting.remove(pendingUse.player().getUniqueId(), pendingUse);
    }

    /**
     * Keeps an item that does not fit in the inventory, or cannot stay in it: with what zMenu gives back when the next menu
     * closes or the player joins, as a dropped one could be taken by anyone.
     */
    void keep(Player player, ItemStack itemStack) {
        this.clearedInventories.get().stash(player, -1, itemStack);
    }

    /**
     * After the emptied inventory is given back, at the lowest priority, and before the server saves the player.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.offered.remove(event.getPlayer().getUniqueId());
        PendingUse pendingUse = this.waiting.get(event.getPlayer().getUniqueId());
        if (pendingUse != null) pendingUse.giveBack();
    }

    /**
     * Gives every use back, when the server stops.
     */
    public void giveBackAll() {
        List.copyOf(this.waiting.values()).forEach(PendingUse::giveBack);
    }
}
