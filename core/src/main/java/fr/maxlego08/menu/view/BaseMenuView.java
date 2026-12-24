package fr.maxlego08.menu.view;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.animation.title.PlayerTitleAnimation;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.exception.InventoryOpenException;
import fr.maxlego08.menu.api.item.dupe.DupeManager;
import fr.maxlego08.menu.api.event.MenuCloseEvent;
import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.api.menu.view.InventoryResult;
import fr.maxlego08.menu.api.menu.view.PlacedItem;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.ViewState;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public abstract class BaseMenuView extends ZUtils implements MenuView {

    private static final AtomicInteger NEXT_MARKER = new AtomicInteger(ThreadLocalRandom.current().nextInt());

    private final int marker = nextMarker();
    protected MenuPlugin plugin;
    protected final Map<Integer, PlacedItem> items = new HashMap<>();
    protected final Map<Integer, PlacedItem> playerInventoryItems = new HashMap<>();
    protected Player player;
    protected int page;
    protected Location openLocation;
    protected MenuOpenRequest request;
    protected Inventory inventory;
    protected Component title;
    protected boolean disableClick = true;
    protected boolean disablePlayerInventoryClick = true;
    private volatile PlayerTitleAnimation playerTitleAnimation;

    private final AtomicReference<ViewState> state = new AtomicReference<>(ViewState.OPENING);
    private volatile boolean frozen = false;
    private volatile boolean leaving;
    private final ClosePrevention closePrevention = new ClosePrevention();

    @Override
    public @NotNull ViewState state() {
        return this.state.get();
    }

    private static int nextMarker() {
        int marker;
        do {
            marker = NEXT_MARKER.getAndIncrement();
        } while (marker == 0 || marker == DupeManager.NO_OWNER);
        return marker;
    }

    /**
     * @return the token this view marks its items with, see {@link DupeManager#protectItem(ItemStack, int)}
     */
    public int getMarker() {
        return this.marker;
    }

    /**
     * Marks an item as shown by this view.
     *
     * @param itemStack the item, changed in place
     * @return the same item
     */
    public @NotNull ItemStack markItem(@NotNull ItemStack itemStack) {
        return this.plugin.getDupeManager().protectItem(itemStack, this.marker);
    }

    /**
     * @return true when the item was marked by this view
     */
    public boolean isOwnItem(@Nullable ItemStack itemStack) {
        if (itemStack == null || this.plugin == null) return false;
        OptionalInt owner = this.plugin.getDupeManager().getOwner(itemStack);
        return owner.isPresent() && owner.getAsInt() == this.marker;
    }

    /**
     * Writes again every button this view shows in the player inventory, through the same listeners as when it was
     * placed: a mode that only hides the slots shows them again after hiding the inventory.
     */
    public void showPlayerInventoryItemsAgain() {
        for (Map.Entry<Integer, PlacedItem> entry : new HashMap<>(this.playerInventoryItems).entrySet()) {
            ItemStack displayItem = entry.getValue().getDisplayItem();
            if (displayItem != null) this.updateItem(true, entry.getKey(), displayItem, true);
        }
    }

    /**
     * Removes every item this view placed in the player inventory, its cursor included. Items of other views and real
     * items are left alone, so it can run while the next menu is already showing its own buttons.
     */
    public void removePlayerInventoryItems() {
        Player target = this.player;
        if (target == null || this.plugin == null) return;
        PlayerInventory playerInventory = target.getInventory();
        for (int slot = 0; slot < playerInventory.getSize(); slot++) {
            if (this.isOwnItem(playerInventory.getItem(slot))) playerInventory.setItem(slot, null);
        }
        if (this.isOwnItem(target.getItemOnCursor())) target.setItemOnCursor(null);
    }

    /**
     * @return true when the item belongs to the player: not empty and not marked by any menu
     */
    protected boolean isRealItem(@Nullable ItemStack itemStack) {
        return itemStack != null && !itemStack.isEmpty() && !this.plugin.getDupeManager().isDupeItem(itemStack);
    }

    /**
     * Writes a menu item in a slot of the player inventory. A real item in the slot is set aside first, with
     * {@link fr.maxlego08.menu.api.menu.saved.ClearedInventoryService#stash}, and given back when the player leaves the
     * menu: a button never replaces a player's item.
     *
     * @param itemStack the item to show, already marked by this view
     */
    protected void writePlayerSlot(int slot, @NotNull ItemStack itemStack) {
        if (this.leaving) return;
        PlayerInventory playerInventory = this.player.getInventory();
        ItemStack current = playerInventory.getItem(slot);
        if (this.isRealItem(current)) {
            this.plugin.getClearedInventoryService().stash(this.player, slot, current);
        }
        playerInventory.setItem(slot, itemStack);
    }

    /**
     * Stops this view from writing in the player inventory, as soon as the player leaves it. The view
     * only closes a tick later, once it is known whether the player switched to another menu, and
     * meanwhile its animations and refreshes would otherwise write over the buttons of that menu.
     */
    public void markLeaving() {
        this.leaving = true;
    }

    /**
     * @return true once the player left this view, so it must not write in their inventory any more
     */
    protected boolean isLeaving() {
        return this.leaving;
    }

    /**
     * @return true when the menu of this view does not let its player close it, see {@code prevent-close}
     */
    protected boolean isPreventClose() {
        return false;
    }

    /**
     * Lets the player close this view from now on, whatever {@code prevent-close} says: something decided to close it.
     */
    protected void allowClose() {
        this.closePrevention.allowClose();
    }

    /**
     * The player closed the window of this view themselves.
     *
     * @return true when the view must be shown to them again
     */
    boolean refusesClose(@NotNull Player player) {
        return this.isPreventClose() && !player.hasPermission(MenuViewListener.BYPASS_PREVENT_CLOSE_PERMISSION) && this.closePrevention.onPlayerClose(System.currentTimeMillis());
    }

    /**
     * Opens the window of this view again, after its player closed it: the same items, page and data, without any open
     * or close action. Its buttons in the player inventory, removed when the window closed, are shown again.
     *
     * @return false when the window stays closed: the view was told to close meanwhile, or another plugin cancelled the
     * opening
     */
    boolean showAgain(@NotNull Player player) {
        if (this.closePrevention.isCloseAllowed()) return false;
        this.leaving = false;
        player.openInventory(this.inventory);
        if (ShownMenus.of(player) != this) {
            this.leaving = true;
            return false;
        }
        this.showPlayerInventoryItemsAgain();
        return true;
    }

    /**
     * Marks the view as shown to the player.
     */
    protected void markOpen() {
        this.state.compareAndSet(ViewState.OPENING, ViewState.OPEN);
    }

    @Override
    public final boolean close(@NotNull CloseReason reason) {
        if (this.state.getAndSet(ViewState.CLOSED) == ViewState.CLOSED) return false;
        PlayerTitleAnimation titleAnimation = this.playerTitleAnimation;
        if (titleAnimation != null) titleAnimation.stop();
        if (this.plugin != null && this.player != null) {
            for (MenuListener listener : this.plugin.getInventoryManager().getInventoryListeners()) {
                listener.onClose(this, reason);
            }
            new MenuCloseEvent(this, reason).call();
        }
        this.removePlayerInventoryItems();
        this.onClosed(reason);
        return true;
    }

    /**
     * Called once, when the view closes, whatever closed it.
     *
     * @param reason why the view closes
     */
    protected void onClosed(@NotNull CloseReason reason) {
    }

    @Override
    public boolean isFrozen() {
        return this.frozen;
    }

    /**
     * Freezes or unfreezes this inventory. A frozen inventory ignores every click, which is used
     * while the opening animation plays.
     *
     * @param frozen whether the inventory must ignore clicks
     */
    public void setFrozen(boolean frozen) {
        this.frozen = frozen;
    }

    /**
     * Creates the inventory with a title already formatted. {@link #getTitle()} gives the title as component.
     */
    protected void createMetaInventory(@NotNull Component title, int size) {
        this.title = title;
        this.inventory = this.paperMetaUpdater().createInventory(title, size, this);
    }

    /**
     * Creates the inventory with a title already formatted, as {@link #createMetaInventory(Component, int)}.
     */
    protected void createMetaInventory(@NotNull Component title, @NotNull InventoryType inventoryType) {
        this.title = title;
        this.inventory = this.paperMetaUpdater().createInventory(title, inventoryType, this);
    }

    private @NotNull MetaUpdater paperMetaUpdater() {
        return this.plugin.getMetaUpdater();
    }

    private void createDefaultInventory() {
        if (this.inventory == null) {
            this.inventory = Bukkit.createInventory(this, 54, "§cDefault Inventory");
        }
    }

    @Override
    public PlacedItem addItem(int slot, ItemStack itemStack) {
        return this.addItem(false, slot, itemStack, true);
    }

    @Override
    public PlacedItem addItem(boolean inPlayerInventory, int slot, ItemStack itemStack) {
        return this.addItem(inPlayerInventory, slot, itemStack, true);
    }

    @Override
    public PlacedItem addItem(int slot, ItemStack itemStack, boolean enableAntiDupe) {
        return this.addItem(false, slot, itemStack, enableAntiDupe);
    }

    @Override
    public PlacedItem addItem(boolean inPlayerInventory, int slot, ItemStack itemStack, boolean enableAntiDupe) {

        this.createDefaultInventory();

        if (itemStack == null) {
            if (Configuration.enableDebug)
                Logger.info("Attention, a null ItemStack was found in slot " + slot + " ! > " + this, Logger.LogType.ERROR);
            return null;
        }

        if (this.isClosed()) return null;

        ItemStack displayStack = itemStack;

        if (inPlayerInventory || (Configuration.enableAntiDupe && enableAntiDupe)) {
            displayStack = this.markItem(itemStack.clone());
        }

        PlacedItem button = new PlacedItem(itemStack, slot, inPlayerInventory, this);

        boolean needCancel = false;
        for (MenuListener inventoryListener : this.plugin.getInventoryManager().getInventoryListeners()) {
            if (inventoryListener.onPlaceItem(this, button, enableAntiDupe)) {
                needCancel = true;
            }
        }

        if (inPlayerInventory) {

            this.playerInventoryItems.put(slot, button);
            if (!needCancel) this.writePlayerSlot(slot, displayStack);
        } else {

            this.items.put(slot, button);
            if (!needCancel) this.inventory.setItem(slot, displayStack);
        }
        return button;
    }

    /**
     * Replaces the item of a button already placed, keeping its click handlers.
     * Goes through the same anti-dupe and inventory listeners as {@link #addItem(boolean, int, ItemStack, boolean)},
     * so a button placed in the player inventory is updated in the player inventory and not in the menu. The item is
     * copied only to be marked: an inventory keeps a copy of the item it is given.
     */
    public void updateItem(boolean inPlayerInventory, int slot, @NotNull ItemStack itemStack, boolean enableAntiDupe) {

        if (this.isClosed()) return;

        PlacedItem button = (inPlayerInventory ? this.playerInventoryItems : this.items).get(slot);
        if (button == null) return;

        ItemStack displayStack = itemStack;

        if (inPlayerInventory || (Configuration.enableAntiDupe && enableAntiDupe)) {
            displayStack = this.markItem(itemStack.clone());
        }

        button.setDisplayItem(itemStack);

        boolean needCancel = false;
        for (MenuListener inventoryListener : this.plugin.getInventoryManager().getInventoryListeners()) {
            if (inventoryListener.onUpdateItem(this, button)) {
                needCancel = true;
            }
        }

        if (needCancel) return;

        if (inPlayerInventory) {
            this.writePlayerSlot(slot, displayStack);
        } else {
            this.inventory.setItem(slot, displayStack);
        }
    }

    @Override
    public void removeItem(int slot) {
        this.items.remove(slot);
    }

    @Override
    public void removePlayerItem(int slot) {
        this.playerInventoryItems.remove(slot);
    }

    @Override
    public void clearItem() {
        this.items.clear();
        this.playerInventoryItems.clear();
    }

    @Override
    public @NonNull Map<Integer, PlacedItem> getItems() {
        return this.items;
    }

    @Nullable
    public PlacedItem getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public @NonNull Map<Integer, PlacedItem> getPlayerInventoryItems() {
        return this.playerInventoryItems;
    }

    @Override
    public boolean isDisableClick() {
        return this.disableClick;
    }

    @Override
    public void setDisableClick(boolean disableClick) {
        this.disableClick = disableClick;
    }

    @Override
    public Player getPlayer() {
        return this.player;
    }

    /**
     * @return the location of the player when this inventory was opened, or null if it was never captured
     */
    @Nullable
    public Location getOpenLocation() {
        return this.openLocation;
    }

    public void setOpenLocation(@Nullable Location openLocation) {
        this.openLocation = openLocation;
    }

    @Override
    public int getPage() {
        return this.page;
    }

    @Override
    public @Nullable MenuOpenRequest getOpenRequest() {
        return this.request;
    }

    public void setOpenRequest(@NotNull MenuOpenRequest request) {
        this.request = request;
    }

    public @NotNull Component getTitle() {
        return this.title;
    }

    protected InventoryResult preOpenInventory(@NotNull MenuPlugin main, @NotNull MenuOpenRequest request) throws InventoryOpenException {

        this.request = request;
        this.page = request.page();
        this.player = request.player();
        this.plugin = main;

        return this.openInventory(main, request);
    }

    public abstract InventoryResult openInventory(@NotNull MenuPlugin main, @NotNull MenuOpenRequest request) throws InventoryOpenException;

    protected void onDrag(InventoryDragEvent event, MenuPlugin plugin, Player player) {
    }

    public @NonNull MenuPlugin getPlugin() {
        return this.plugin;
    }

    public void setPlugin(MenuPlugin plugin) {
        this.plugin = plugin;
    }

    public void postOpen(@NotNull MenuPlugin plugin, @NotNull MenuOpenRequest request) {
    }

    protected void onPostOpen(@NotNull MenuPlugin plugin, @NotNull MenuOpenRequest request) {}

    @Override
    public @NotNull Inventory getInventory() {
        return this.inventory;
    }

    public boolean isDisablePlayerInventoryClick() {
        return this.disablePlayerInventoryClick;
    }

    public void setDisablePlayerInventoryClick(boolean disablePlayerInventoryClick) {
        this.disablePlayerInventoryClick = disablePlayerInventoryClick;
    }

    @Override
    public void setPlayerTitleAnimation(PlayerTitleAnimation playerTitleAnimation){
        PlayerTitleAnimation previous = this.playerTitleAnimation;
        this.playerTitleAnimation = playerTitleAnimation;
        if (previous != null && previous != playerTitleAnimation) previous.stop();
        if (playerTitleAnimation != null && this.isClosed()) playerTitleAnimation.stop();
    }

    @Override
    public PlayerTitleAnimation getPlayerTitleAnimation(){
        return this.playerTitleAnimation;
    }

    @Override
    public @Nullable TitleAnimation getTitleAnimation() {
        return null;
    }

    @Override
    public @NotNull ClearInventoryMode getClearInventoryMode() {
        return ClearInventoryMode.DEFAULT;
    }

    @Override
    public <T> @NotNull T setting(@NotNull Setting<T> setting) {
        if (ZMenuSettings.SCHEMA.contains(setting)) return this.menuSettings().resolve(setting);
        return this.menuSettings().resolve(setting, MenuSettingsSupport.serverValues(this.plugin == null ? null : this.plugin.getSettingsService(), setting));
    }

    /**
     * @return the settings the menu of this view changes for itself
     */
    protected @NotNull MenuSettings menuSettings() {
        return MenuSettings.EMPTY;
    }

    public void onInventoryClick(InventoryClickEvent event, MenuPlugin plugin, Player player) {

    }
}
