package fr.maxlego08.menu.view;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.animation.title.PlayerTitleAnimation;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.exception.InventoryOpenException;
import fr.maxlego08.menu.api.event.MenuCloseEvent;
import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.api.menu.view.InventoryResult;
import fr.maxlego08.menu.api.menu.view.PlacedItem;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.ViewState;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.common.utils.ZUtils;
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
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public abstract class BaseMenuView extends ZUtils implements MenuView {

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

    @Override
    public @NotNull ViewState state() {
        return this.state.get();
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

        ItemStack displayStack = itemStack.clone();

        if (Configuration.enableAntiDupe && enableAntiDupe) {
            displayStack = this.plugin.getDupeManager().protectItem(displayStack);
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
            if (!needCancel) this.player.getInventory().setItem(slot, displayStack);
        } else {

            this.items.put(slot, button);
            if (!needCancel) this.inventory.setItem(slot, displayStack);
        }
        return button;
    }

    /**
     * Replaces the item of a button already placed, keeping its click handlers.
     * Goes through the same anti-dupe and inventory listeners as {@link #addItem(boolean, int, ItemStack, boolean)},
     * so a button placed in the player inventory is updated in the player inventory and not in the menu.
     */
    public void updateItem(boolean inPlayerInventory, int slot, @NotNull ItemStack itemStack, boolean enableAntiDupe) {

        if (this.isClosed()) return;

        PlacedItem button = (inPlayerInventory ? this.playerInventoryItems : this.items).get(slot);
        if (button == null) return;

        ItemStack displayStack = itemStack.clone();

        if (Configuration.enableAntiDupe && enableAntiDupe) {
            displayStack = this.plugin.getDupeManager().protectItem(displayStack);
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
            this.player.getInventory().setItem(slot, displayStack);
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
        this.playerTitleAnimation = playerTitleAnimation;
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
    public boolean isClickLimiterEnabled() {
        return true;
    }

    public void onInventoryClick(InventoryClickEvent event, MenuPlugin plugin, Player player) {

    }
}
