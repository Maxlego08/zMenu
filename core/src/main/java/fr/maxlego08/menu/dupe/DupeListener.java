package fr.maxlego08.menu.dupe;

import fr.maxlego08.menu.api.item.dupe.DupeManager;
import fr.maxlego08.menu.api.item.dupe.RemovalSource;
import fr.maxlego08.menu.view.BaseMenuView;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.Nullable;

import java.util.OptionalInt;

/**
 * Keeps the items zMenu shows inside its menus, whatever {@code enable-anti-dupe} says: the buttons zMenu writes in the
 * player inventory are always marked (see {@link DupeManager}), and so are the menu items when anti-dupe is on.
 *
 * <p>A marked item of the menu the player has open is <em>live</em>: moving it is cancelled and it stays where it is.
 * Any other marked item is <em>stale</em>, a copy that escaped a menu: the action is cancelled and the item removed.</p>
 */
public class DupeListener implements Listener {

    private final DupeManager dupeManager;
    private final DupeAlertService alerts;

    public DupeListener(DupeManager dupeManager, DupeAlertService alerts) {
        this.dupeManager = dupeManager;
        this.alerts = alerts;
    }

    /**
     * Tells the alerts a player used a stale item, already removed.
     */
    private void report(Player player, @Nullable ItemStack removed, RemovalSource source) {
        if (removed == null || removed.getType().isAir()) return;
        this.alerts.removed(player, removed, source);
    }

    private static @Nullable ItemStack copy(@Nullable ItemStack itemStack) {
        return itemStack == null ? null : itemStack.clone();
    }

    private enum Marker {
        REAL, LIVE, STALE
    }

    private Marker marker(Player player, @Nullable ItemStack itemStack) {
        if (itemStack == null || itemStack.getType().isAir() || !this.dupeManager.isDupeItem(itemStack)) return Marker.REAL;
        OptionalInt owner = this.dupeManager.getOwner(itemStack);
        if (owner.isEmpty()) return Marker.STALE;
        Inventory top = player.getOpenInventory().getTopInventory();
        InventoryHolder holder = top == null ? null : top.getHolder();
        if (holder instanceof BaseMenuView view && !view.isClosed() && view.getMarker() == owner.getAsInt()) return Marker.LIVE;
        return Marker.STALE;
    }

    private boolean isMarked(@Nullable ItemStack itemStack) {
        return itemStack != null && !itemStack.getType().isAir() && this.dupeManager.isDupeItem(itemStack);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        EquipmentSlot hand = event.getHand();
        if (hand == null) return;
        Player player = event.getPlayer();
        ItemStack item = copy(event.getItem());
        Marker marker = this.marker(player, item);
        if (marker == Marker.REAL) return;
        event.setCancelled(true);
        if (marker == Marker.STALE) {
            player.getInventory().setItem(hand, null);
            this.report(player, item, RemovalSource.INTERACT);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        EquipmentSlot hand = event.getHand();
        ItemStack item = copy(player.getInventory().getItem(hand));
        Marker marker = this.marker(player, item);
        if (marker == Marker.REAL) return;
        event.setCancelled(true);
        if (marker == Marker.STALE) {
            player.getInventory().setItem(hand, null);
            this.report(player, item, RemovalSource.INTERACT_ENTITY);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        ItemStack item = copy(event.getItem());
        Marker marker = this.marker(player, item);
        if (marker == Marker.REAL) return;
        event.setCancelled(true);
        if (marker == Marker.STALE) {
            player.getInventory().setItem(event.getHand(), null);
            this.report(player, item, RemovalSource.CONSUME);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Item item = event.getItemDrop();
        ItemStack itemStack = copy(item.getItemStack());
        if (!this.isMarked(itemStack)) return;
        item.remove();
        this.report(event.getPlayer(), itemStack, RemovalSource.DROP);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        ItemStack item = copy(event.getItemInHand());
        Marker marker = this.marker(player, item);
        if (marker == Marker.REAL) return;
        event.setCancelled(true);
        if (marker == Marker.STALE) {
            player.getInventory().setItem(event.getHand(), null);
            this.report(player, item, RemovalSource.PLACE);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPickup(EntityPickupItemEvent event) {
        Item item = event.getItem();
        ItemStack itemStack = copy(item.getItemStack());
        if (!this.isMarked(itemStack)) return;
        event.setCancelled(true);
        item.remove();
        if (event.getEntity() instanceof Player player) this.report(player, itemStack, RemovalSource.PICKUP);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onHopperPickup(InventoryPickupItemEvent event) {
        Item item = event.getItem();
        if (!this.isMarked(item.getItemStack())) return;
        event.setCancelled(true);
        item.remove();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        PlayerInventory inventory = player.getInventory();
        ItemStack mainHandItem = copy(inventory.getItemInMainHand());
        ItemStack offHandItem = copy(inventory.getItemInOffHand());
        Marker mainHand = this.marker(player, mainHandItem);
        Marker offHand = this.marker(player, offHandItem);
        Marker main = this.marker(player, event.getMainHandItem());
        Marker off = this.marker(player, event.getOffHandItem());
        if (mainHand == Marker.REAL && offHand == Marker.REAL && main == Marker.REAL && off == Marker.REAL) return;
        event.setCancelled(true);
        if (mainHand == Marker.STALE) {
            inventory.setItemInMainHand(null);
            this.report(player, mainHandItem, RemovalSource.SWAP);
        }
        if (offHand == Marker.STALE) {
            inventory.setItemInOffHand(null);
            this.report(player, offHandItem, RemovalSource.SWAP);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        PlayerInventory inventory = player.getInventory();

        ItemStack currentItem = copy(event.getCurrentItem());
        ItemStack cursorItem = copy(event.getCursor());
        int hotbarButton = event.getHotbarButton();
        ItemStack hotbarItem = event.getClick() == ClickType.NUMBER_KEY && hotbarButton >= 0 ? copy(inventory.getItem(hotbarButton)) : null;
        ItemStack offHandItem = event.getClick() == ClickType.SWAP_OFFHAND ? copy(inventory.getItemInOffHand()) : null;
        Marker current = this.marker(player, currentItem);
        Marker cursor = this.marker(player, cursorItem);
        Marker hotbar = this.marker(player, hotbarItem);
        Marker offHand = this.marker(player, offHandItem);
        if (current == Marker.REAL && cursor == Marker.REAL && hotbar == Marker.REAL && offHand == Marker.REAL) return;

        event.setCancelled(true);
        if (current == Marker.STALE) {
            event.setCurrentItem(null);
            this.report(player, currentItem, RemovalSource.CLICK);
        }
        if (cursor == Marker.STALE) {
            player.setItemOnCursor(null);
            this.report(player, cursorItem, RemovalSource.CLICK);
        }
        if (hotbar == Marker.STALE) {
            inventory.setItem(hotbarButton, null);
            this.report(player, hotbarItem, RemovalSource.CLICK);
        }
        if (offHand == Marker.STALE) {
            inventory.setItemInOffHand(null);
            this.report(player, offHandItem, RemovalSource.CLICK);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (this.isMarked(event.getOldCursor())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(this::isMarked);
        event.getItemsToKeep().removeIf(this::isMarked);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.alerts.forget(event.getPlayer());
    }
}
