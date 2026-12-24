package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.scheduler.MenuScheduler;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.Input;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Reads the text of the items again when a player may be about to look at them. Opening their own inventory sends nothing
 * to the server, but the client releases the movement keys when a screen opens, and tells it: that is the same as a player
 * who stops walking.
 */
public final class LiveItemTextListener implements Listener {

    /**
     * A player still slides or falls after the keys are released.
     */
    private static final long SETTLED_TICKS = 10L;

    private final MenuScheduler scheduler;
    private final LiveItemText liveItemText;

    public LiveItemTextListener(@NotNull MenuScheduler scheduler, @NotNull LiveItemText liveItemText) {
        this.scheduler = scheduler;
        this.liveItemText = liveItemText;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        this.liveItemText.refresh(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInput(PlayerInputEvent event) {
        Input input = event.getInput();
        if (input.isForward() || input.isBackward() || input.isLeft() || input.isRight() || input.isJump()) return;
        Player player = event.getPlayer();
        this.liveItemText.refresh(player);
        if (this.liveItemText.isShownTo(player.getUniqueId())) {
            this.scheduler.runAtEntityLater(player, () -> this.liveItemText.refresh(player), SETTLED_TICKS);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player) this.liveItemText.prepare(player, event.getInventory());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSlotChange(PlayerInventorySlotChangeEvent event) {
        this.liveItemText.prepare(event.getPlayer(), event.getNewItemStack());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent event) {
        this.refreshNextTick(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) this.refreshNextTick(player);
    }

    private void refreshNextTick(Player player) {
        if (!this.liveItemText.isShownTo(player.getUniqueId())) return;
        this.scheduler.runAtEntityLater(player, () -> this.liveItemText.refresh(player), 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.liveItemText.forget(event.getPlayer().getUniqueId());
    }
}
