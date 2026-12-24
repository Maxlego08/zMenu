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
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Uses the items that do something when a player clicks with them. Asked last, so a click another plugin denied is left
 * alone.
 *
 * <p>One click of a player can reach the server several times: once per hand, and once more in the air after a block or an
 * entity. Only the first one that uses an item counts. The arm also swings after a right click or a dropped item, which
 * the server takes for a left click: it is none.</p>
 */
public final class ItemClickListener implements Listener {

    private static final int SAME_CLICK_TICKS = 1;

    private final List<ItemUseSource> sources;
    private final ClickCooldowns<String> cooldowns = new ClickCooldowns<>();
    private final Set<UUID> refusedByServer = ConcurrentHashMap.newKeySet();
    private final Map<UUID, LastUse> lastUses = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> armSwings = new ConcurrentHashMap<>();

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

    /**
     * While an item shows its cooldown, the server refuses it before any plugin sees the click on a block. Seen first here,
     * to tell it from an item another plugin refuses.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onServerRefusal(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (event.useItemInHand() == Event.Result.DENY && item != null && event.getPlayer().hasCooldown(item)) {
            this.refusedByServer.add(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        boolean byServer = this.refusedByServer.remove(event.getPlayer().getUniqueId());
        if (event.getAction() == Action.PHYSICAL) return;
        if (!event.getAction().isLeftClick()) this.armSwings(event.getPlayer());
        else if (this.isArmSwing(event.getPlayer())) return;
        boolean refused = event.useItemInHand() == Event.Result.DENY && !byServer;
        this.click(event, event.getPlayer(), event.getAction().isLeftClick(), byServer, () -> refused ? null : ItemClick.of(event));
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

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDrop(PlayerDropItemEvent event) {
        this.armSwings(event.getPlayer());
    }

    /**
     * The client swings the arm of the player right after this.
     */
    private void armSwings(Player player) {
        this.armSwings.put(player.getUniqueId(), Bukkit.getCurrentTick());
    }

    private boolean isArmSwing(Player player) {
        Integer tick = this.armSwings.get(player.getUniqueId());
        int ticks = tick == null ? -1 : Bukkit.getCurrentTick() - tick;
        return ticks >= 0 && ticks <= SAME_CLICK_TICKS;
    }

    private void clickEntity(PlayerInteractEntityEvent event) {
        this.armSwings(event.getPlayer());
        this.click(event, event.getPlayer(), false, false, () -> ItemClick.onEntity(event.getPlayer(), event.getHand(), false));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        this.click(event, event.getPlayer(), true, false, () -> ItemClick.onEntity(event.getPlayer(), EquipmentSlot.HAND, true));
    }

    /**
     * @param shownCooldown true when the server refused the item because it shows a cooldown
     * @param clicked       gives the click, or null when no item clicked or another plugin refused it
     */
    private void click(Cancellable event, Player player, boolean left, boolean shownCooldown, Supplier<@Nullable ItemClick> clicked) {
        int tick = Bukkit.getCurrentTick();
        LastUse last = this.lastUses.get(player.getUniqueId());
        if (last != null && last.isSameClick(tick, left)) {
            if (last.cancelled()) event.setCancelled(true);
            return;
        }

        ItemClick click = clicked.get();
        ItemUse use = click == null ? null : this.find(click);
        if (use == null || shownCooldown && !use.showsCooldown()) return;

        this.lastUses.put(player.getUniqueId(), new LastUse(tick, left, use.cancelsClick()));
        if (use.cancelsClick()) event.setCancelled(true);

        long now = System.currentTimeMillis();
        long remaining = use.cooldownMillis() > 0 ? this.cooldowns.remaining(player.getUniqueId(), use.cooldownId(), now) : 0;
        if (remaining > 0) {
            use.onCooldown(click, remaining);
            return;
        }
        if (!new ClickItemUseEvent(player, click.item(), click.hand(), click.type(), click.target(), use.menu(), use.itemId()).callEvent()) return;
        if (use.use(click) && use.cooldownMillis() > 0) {
            this.cooldowns.start(player.getUniqueId(), use.cooldownId(), now, use.cooldownMillis());
            if (use.showsCooldown()) use.showCooldown(click);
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
        this.armSwings.remove(uniqueId);
        this.refusedByServer.remove(uniqueId);
    }
}
