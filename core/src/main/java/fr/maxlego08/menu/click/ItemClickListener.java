package fr.maxlego08.menu.click;

import fr.maxlego08.menu.common.utils.ClickCooldowns;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Uses the items that do something when a player clicks with them. Asked last, so a click another plugin denied is left
 * alone.
 *
 * <p>One click of a player can reach the server several times: once per hand, and once more in the air after a block.
 * Only the first one that uses an item counts.</p>
 */
public final class ItemClickListener implements Listener {

    private static final int SAME_CLICK_TICKS = 1;

    private final List<ClickItemSource> sources;
    private final ClickCooldowns<String> cooldowns = new ClickCooldowns<>();
    private final Map<UUID, LastUse> lastUses = new ConcurrentHashMap<>();

    /**
     * @param sources asked in order, the first one that knows the item wins
     */
    public ItemClickListener(@NotNull List<ClickItemSource> sources) {
        this.sources = List.copyOf(sources);
    }

    /**
     * The last click of a player that used an item.
     */
    private record LastUse(int tick, boolean left, boolean cancelled) {

        boolean isSameClick(int now, boolean left) {
            return this.left == left && now - this.tick >= 0 && now - this.tick <= SAME_CLICK_TICKS;
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL) return;

        Player player = event.getPlayer();
        int tick = Bukkit.getCurrentTick();
        boolean left = event.getAction().isLeftClick();

        LastUse last = this.lastUses.get(player.getUniqueId());
        if (last != null && last.isSameClick(tick, left)) {
            if (last.cancelled()) event.setCancelled(true);
            return;
        }

        if (event.useItemInHand() == Event.Result.DENY) return;
        ItemClick click = ItemClick.of(event);
        if (click == null) return;
        ClickItem clickItem = this.find(click);
        if (clickItem == null) return;

        this.lastUses.put(player.getUniqueId(), new LastUse(tick, left, clickItem.cancelsClick()));
        if (clickItem.cancelsClick()) event.setCancelled(true);

        long now = System.currentTimeMillis();
        if (clickItem.cooldownMillis() > 0 && this.cooldowns.isRunning(player.getUniqueId(), clickItem.cooldownId(), now)) return;
        if (clickItem.use(click) && clickItem.cooldownMillis() > 0) {
            this.cooldowns.start(player.getUniqueId(), clickItem.cooldownId(), now, clickItem.cooldownMillis());
        }
    }

    private @Nullable ClickItem find(ItemClick click) {
        for (ClickItemSource source : this.sources) {
            ClickItem clickItem = source.find(click);
            if (clickItem != null) return clickItem;
        }
        return null;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uniqueId = event.getPlayer().getUniqueId();
        this.cooldowns.forget(uniqueId);
        this.lastUses.remove(uniqueId);
    }
}
