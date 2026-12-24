package fr.maxlego08.menu.view;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import fr.maxlego08.menu.ZCommandManager;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.PlacedItem;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.listener.ListenerAdapter;
import fr.maxlego08.menu.common.utils.ClickCooldowns;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public class MenuViewListener extends ListenerAdapter {

    /**
     * Lets a player close the menus with {@code prevent-close}.
     */
    public static final String BYPASS_PREVENT_CLOSE_PERMISSION = "zmenu.prevent-close.bypass";

    private final ZMenuPlugin plugin;
    private static final Key UNKNOWN_MENU = ZMenuKeys.key("unknown");
    private final ClickCooldowns<Key> clickCooldowns = new ClickCooldowns<>();

    /**
     * The views whose window closed, closed for good or shown again one tick later, by player: a player who leaves
     * within that tick still gets them closed.
     */
    private final Map<UUID, BaseMenuView> closing = new ConcurrentHashMap<>();
    private static final int OUTSIDE_RAW_SLOT = -999;
    private final Cache<String, Long> clickErrorLastLog = CacheBuilder.newBuilder().maximumSize(500).build();


    public MenuViewListener(ZMenuPlugin plugin) {
        super();
        this.plugin = plugin;
    }

    @Override
    protected void onInventoryOpen(InventoryOpenEvent event, Player player) {
        if (ShownMenus.of(event.getInventory()) instanceof BaseMenuView inventory && inventory.getOpenLocation() == null) {
            inventory.setOpenLocation(player.getLocation().clone());
        }
    }

    @Override
    protected void onInventoryClick(InventoryClickEvent event, Player player) {

        if (event.getClickedInventory() == null) {
            return;
        }

        // Belt and braces. A raw slot outside the view already resolves to no clicked inventory,
        // so the check above rejects it, and the slot is only ever used as a map key below, never
        // as an array index. This makes the invariant explicit so a later change to the null check
        // above cannot quietly widen what reaches a button.
        if (!isRawSlotValid(event)) {
            event.setCancelled(true);
            return;
        }

        if (ShownMenus.of(player) instanceof BaseMenuView inventory) {

            if (inventory.isFrozen()) {
                event.setCancelled(true);
                return;
            }

            boolean inPlayerInventory = event.getClickedInventory().getType().equals(InventoryType.PLAYER);

            boolean disableClick = inPlayerInventory ? inventory.isDisablePlayerInventoryClick() : inventory.isDisableClick();
            if (disableClick || (inPlayerInventory && movesIntoMenu(event.getAction()))) event.setCancelled(true);

            inventory.onInventoryClick(event, this.plugin, player);
            this.handleClick(inPlayerInventory, player, inventory, event);
        }
    }

    /**
     * A click in the player's inventory that would move items between it and the menu without a
     * button seeing them: a shift-click puts the item in the first free menu slot, a double-click
     * gathers matching items from the menu too. Draggable buttons only take items placed on them.
     */
    private static boolean movesIntoMenu(InventoryAction action) {
        return action == InventoryAction.MOVE_TO_OTHER_INVENTORY || action == InventoryAction.COLLECT_TO_CURSOR;
    }

    private void handleClick(boolean inPlayerInventory, Player player, BaseMenuView inventory, InventoryClickEvent event) {

        if (this.hasMovedTooFar(player, inventory)) {
            event.setCancelled(true);
            this.closeGhostInventory(player);
            return;
        }

        if (inventory.setting(ZMenuSettings.COOLDOWN_CLICK)) {
            Key menu = inventory.getMenuInventory() == null ? UNKNOWN_MENU : inventory.getMenuInventory().key();
            long now = System.currentTimeMillis();
            if (this.clickCooldowns.isRunning(player.getUniqueId(), menu, now)) {
                event.setCancelled(true);
                message(player, Message.CLICK_COOLDOWN);
                return;
            }
            this.clickCooldowns.start(player.getUniqueId(), menu, now, inventory.setting(ZMenuSettings.COOLDOWN_CLICK_MILLISECONDS));
        }

        PlacedItem button = (inPlayerInventory ? inventory.getPlayerInventoryItems() : inventory.getItems()).getOrDefault(event.getSlot(), null);
        if (button != null) {

            this.plugin.getInventoryManager().getInventoryListeners().forEach(listener -> listener.onButtonClick(inventory, button));

            try {
                button.onClick(event);
            } catch (Exception exception) {
                // Contain the failure here. Letting it escape into the Bukkit event dispatch meant
                // a full stack trace per click, so a player clicking a button whose actions throw
                // could fill the console and the log file as fast as they could click.
                event.setCancelled(true);
                this.logClickError(player, inventory, event.getSlot(), exception);
            }
        }
    }

    /**
     * Checks that the raw slot of a click is one this view can actually contain.
     *
     * @param event The click.
     * @return True when the raw slot is usable, or is the "clicked outside" marker.
     */
    private static boolean isRawSlotValid(InventoryClickEvent event) {
        int rawSlot = event.getRawSlot();
        if (rawSlot == OUTSIDE_RAW_SLOT) return true;
        return rawSlot >= 0 && rawSlot < event.getView().countSlots();
    }

    /**
     * Logs a button failure, at most once per cooldown per button.
     *
     * <p>The first failure for a given button is logged with its stack trace, later ones inside the
     * cooldown window are dropped, so a repeated failure cannot flood the console or the disk.</p>
     */
    private void logClickError(Player player, BaseMenuView inventory, int slot, Exception exception) {

        String key = inventory.getClass().getName() + '#' + (inventory.getMenuInventory() == null ? "" : inventory.getMenuInventory().key().asString()) + '@' + slot;
        long now = System.currentTimeMillis();
        long cooldown = Configuration.clickErrorLogCooldownSeconds * 1000L;

        if (cooldown > 0) {
            Long lastLog = this.clickErrorLastLog.getIfPresent(key);
            if (lastLog != null && now - lastLog < cooldown) {
                return;
            }
        }
        this.clickErrorLastLog.put(key, now);

        Logger.info("Error while handling a click of " + player.getName() + " on slot " + slot
                + " of inventory " + inventory.getClass().getSimpleName()
                + (Configuration.clickErrorLogCooldownSeconds > 0
                ? " (further errors on this button are muted for " + Configuration.clickErrorLogCooldownSeconds + "s)"
                : ""), Logger.LogType.ERROR);
        Logger.error(exception);
    }

    @Override
    protected void onInventoryClose(InventoryCloseEvent event, Player player) {
        if (!(ShownMenus.of(event.getView().getTopInventory()) instanceof BaseMenuView oldView)) return;
        oldView.markLeaving();
        oldView.removePlayerInventoryItems();
        if (player.isDead()) {
            this.closeView(player, oldView, CloseReason.DEATH);
            return;
        }
        if (event.getReason() == InventoryCloseEvent.Reason.DISCONNECT) {
            this.closeView(player, oldView, CloseReason.QUIT);
            return;
        }
        if (!this.plugin.isEnabled()) {
            this.closeView(player, oldView, CloseReason.CLOSED);
            return;
        }
        boolean shownAgain = event.getReason() == InventoryCloseEvent.Reason.PLAYER && oldView.refusesClose(player);
        this.closing.put(player.getUniqueId(), oldView);
        this.plugin.getScheduler().runAtEntityLater(player, () -> {
            this.closing.remove(player.getUniqueId(), oldView);
            if (oldView.isClosed()) return;
            MenuView newView = ShownMenus.of(player);
            if (newView != null) {
                this.plugin.getInventoryManager().getInventoryListeners().forEach(listener -> listener.onSwitch(oldView, newView));
                oldView.close(CloseReason.SWITCH);
            } else if (!shownAgain || !this.canShowAgain(player, oldView) || !oldView.showAgain(player)) {
                this.closeView(player, oldView, CloseReason.CLOSED);
            }
        }, 1);
    }

    /**
     * Whether the player still has no window open and no other menu is being opened for them: their session shows that
     * menu as soon as it is built.
     */
    private boolean canShowAgain(Player player, BaseMenuView view) {
        InventoryType shown = player.getOpenInventory().getType();
        if (shown != InventoryType.CRAFTING && shown != InventoryType.CREATIVE) return false;
        return this.plugin.getInventoryManager().session(player).currentView().orElse(null) == view;
    }

    /**
     * Closes a view the player leaves the menus from: their session is emptied, then the view closed. Does nothing for
     * a view already closed.
     */
    private void closeView(Player player, BaseMenuView view, CloseReason reason) {
        if (view.isClosed()) return;
        this.plugin.getInventoryManager().session(player).clearIfShowing(view);
        view.close(reason);
    }

    @Override
    protected void onInventoryDrag(InventoryDragEvent event, Player player) {
        if (ShownMenus.of(event.getView().getTopInventory()) instanceof BaseMenuView inventory) {
            event.setCancelled(true);
            if (inventory.isFrozen()) return;
            inventory.onDrag(event, this.plugin, player);
        }
    }

    @Override
    public void onPickUp(EntityPickupItemEvent event, Player player) {
        MenuView shown = ShownMenus.of(player);
        MenuView view = shown == null ? this.closing.get(player.getUniqueId()) : shown;
        if (view != null) {
            if (view.getMenuInventory() instanceof ContainerMenu containerInventory && (containerInventory.shouldCancelItemPickup() || containerInventory.clearInventory())) {
                event.setCancelled(true);
            }
        }
    }

    @Override
    protected void onDeath(PlayerDeathEvent event, Player player) {
        BaseMenuView closingView = this.closing.remove(player.getUniqueId());
        if (closingView != null) this.closeView(player, closingView, CloseReason.DEATH);
        if (ShownMenus.of(player) instanceof BaseMenuView view) {
            this.closeView(player, view, CloseReason.DEATH);
        }
    }

    @Override
    protected void onMove(PlayerMoveEvent event, Player player) {
        this.checkDistance(player);
    }

    @Override
    protected void onTeleport(PlayerTeleportEvent event, Player player) {
        this.checkDistance(player);
    }

    @Override
    protected void onDamage(EntityDamageEvent event, Player player) {
        if (ShownMenus.of(player) instanceof BaseMenuView inventory && inventory.setting(ZMenuSettings.CLOSE_ON_DAMAGE)) {
            this.closeGhostInventory(player);
        }
    }

    /**
     * Closes the open menu when the player left the location where it was opened.
     */
    private void checkDistance(Player player) {
        if (ShownMenus.of(player) instanceof BaseMenuView inventory && this.hasMovedTooFar(player, inventory)) {
            this.closeGhostInventory(player);
        }
    }

    /**
     * @return true if the player is further than the max-move-distance of the menu from where the inventory was opened.
     * Returns false when no opening location was captured, so a menu is never closed by mistake.
     */
    private boolean hasMovedTooFar(Player player, BaseMenuView inventory) {
        if (!inventory.setting(ZMenuSettings.CLOSE_ON_MOVE)) return false;

        Location openLocation = inventory.getOpenLocation();
        if (openLocation == null || openLocation.getWorld() == null) return false;

        Location currentLocation = player.getLocation();
        if (!openLocation.getWorld().equals(currentLocation.getWorld())) return true;

        double maxDistance = inventory.setting(ZMenuSettings.MAX_MOVE_DISTANCE);
        return openLocation.distanceSquared(currentLocation) > maxDistance * maxDistance;
    }

    private void closeGhostInventory(Player player) {
        this.plugin.getScheduler().runAtEntity(player, task -> player.closeInventory());
    }

    public void close() {
        this.close(v -> !v.isClosed());
    }

    public void close(Predicate<MenuView> predicate) {
        if (!this.plugin.isEnabled()) {
            Bukkit.getOnlinePlayers().forEach(player -> this.needClose(player, predicate));
            return;
        }
        Bukkit.getOnlinePlayers().forEach(player -> this.plugin.getScheduler().runAtEntity(player, task -> this.needClose(player, predicate)));
    }

    private void needClose(Player player, Predicate<MenuView> predicate) {
        BaseMenuView closingView = this.closing.get(player.getUniqueId());
        if (closingView != null && predicate.test(closingView)) {
            closingView.allowClose();
            if (!this.plugin.isEnabled()) this.closeView(player, closingView, CloseReason.CLOSED);
        }
        if (!(ShownMenus.of(player) instanceof BaseMenuView view) || !predicate.test(view)) return;
        if (player.isOnline()) player.closeInventory();
        if (!this.plugin.isEnabled() && !view.isClosed()) {
            view.removePlayerInventoryItems();
            this.closeView(player, view, CloseReason.CLOSED);
        }
    }

    @Override
    protected void onConnect(PlayerJoinEvent event, Player player) {
        this.plugin.getInventoryManager().getAnimationManager().getHistory().load(player);

        // Send information to me, because I like to know
        if (player.getName().equals("Maxlego08")) {
            this.plugin.getScheduler().runAtEntityLater(player, w -> sendText(player, "&aLe serveur utilise &2zMenu v" + this.plugin.getDescription().getVersion()), 20);
        }
    }

    @Override
    protected void onQuit(PlayerQuitEvent event, Player player) {
        BaseMenuView closingView = this.closing.remove(player.getUniqueId());
        if (closingView != null) this.closeView(player, closingView, CloseReason.QUIT);
        if (ShownMenus.of(player) instanceof BaseMenuView view) {
            this.closeView(player, view, CloseReason.QUIT);
        }
        this.clickCooldowns.forget(player.getUniqueId());
        this.plugin.getInventoryManager().removeSession(player.getUniqueId());
        this.plugin.getInventoryManager().getPaginationManager().removePlayerStates(player.getUniqueId());
        this.plugin.getInventoryManager().getAnimationManager().getHistory().unload(player.getUniqueId());
        if (this.plugin.getCommandManager() instanceof ZCommandManager commandManager) {
            commandManager.removePlayerArguments(player.getUniqueId());
        }
    }
}
