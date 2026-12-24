package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.event.ClickItemUseEvent;
import fr.maxlego08.menu.common.utils.ClickCooldowns;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Uses the items that do something when a player clicks with them. Asked last, so a click another plugin denied is left
 * alone.
 *
 * <p>One click of a player can reach the server several times: once per hand, and once more in the air after a block or an
 * entity.
 * Only the first one that uses an item counts.</p>
 */
public final class ItemClickListener implements Listener {

    private static final int SAME_CLICK_TICKS = 1;

    private final List<ItemUseSource> sources;
    private final ClickCooldowns<String> cooldowns = new ClickCooldowns<>();
    private final Map<UUID, LastUse> lastUses = new ConcurrentHashMap<>();

    /**
     * @param sources asked in order, the first one that knows the item wins
     */
    public ItemClickListener(@NotNull List<ItemUseSource> sources) {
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
        boolean refused = event.useItemInHand() == Event.Result.DENY;
        this.click(event, event.getPlayer(), event.getAction().isLeftClick(), () -> refused ? null : ItemClick.of(event));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        this.clickEntity(event);
    }

    /**
     * The client sends nothing else for an armor stand, and this one before {@link PlayerInteractEntityEvent} for the
     * other entities.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractArmorStand(PlayerInteractAtEntityEvent event) {
        if (event.getRightClicked() instanceof ArmorStand) this.clickEntity(event);
    }

    private void clickEntity(PlayerInteractEntityEvent event) {
        this.click(event, event.getPlayer(), false, () -> ItemClick.onEntity(event.getPlayer(), event.getHand(), false));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        this.click(event, event.getPlayer(), true, () -> ItemClick.onEntity(event.getPlayer(), EquipmentSlot.HAND, true));
    }

    /**
     * @param clicked gives the click, or null when no item clicked or another plugin refused it
     */
    private void click(Cancellable event, Player player, boolean left, Supplier<@Nullable ItemClick> clicked) {
        int tick = Bukkit.getCurrentTick();
        LastUse last = this.lastUses.get(player.getUniqueId());
        if (last != null && last.isSameClick(tick, left)) {
            if (last.cancelled()) event.setCancelled(true);
            return;
        }

        ItemClick click = clicked.get();
        ItemUse use = click == null ? null : this.find(click);
        if (use == null) return;

        this.lastUses.put(player.getUniqueId(), new LastUse(tick, left, use.cancelsClick()));
        if (use.cancelsClick()) event.setCancelled(true);

        long now = System.currentTimeMillis();
        if (use.cooldownMillis() > 0 && this.cooldowns.isRunning(player.getUniqueId(), use.cooldownId(), now)) return;
        if (!new ClickItemUseEvent(player, click.item(), click.hand(), click.type(), click.target(), use.menu(), use.itemId()).callEvent()) return;
        if (use.use(click) && use.cooldownMillis() > 0) {
            this.cooldowns.start(player.getUniqueId(), use.cooldownId(), now, use.cooldownMillis());
        }
    }

    private @Nullable ItemUse find(ItemClick click) {
        for (ItemUseSource source : this.sources) {
            ItemUse use = source.find(click);
            if (use != null) return use;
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
