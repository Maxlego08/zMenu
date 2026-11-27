package fr.maxlego08.menu.inventory;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.animation.title.PlayerTitleAnimation;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.engine.BaseInventory;
import fr.maxlego08.menu.api.menu.engine.InventoryResult;
import fr.maxlego08.menu.api.menu.engine.ItemButton;
import fr.maxlego08.menu.api.exception.InventoryOpenException;
import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.option.ClearInvType;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public abstract class VInventory extends ZUtils implements Cloneable, BaseInventory {

    protected int id;
    protected MenuPlugin plugin;
    protected final Map<Integer, ItemButton> items = new HashMap<>();
    protected final Map<Integer, ItemButton> playerInventoryItems = new HashMap<>();
    protected Player player;
    protected int page;
    protected Location openLocation;
    protected MenuOpenRequest request;
    protected Inventory inventory;
    protected String guiName;
    private Supplier<String> guiNameSupplier;
    protected boolean disableClick = true;
    protected boolean disablePlayerInventoryClick = true;
    protected boolean isClickLimiterEnabled = true;
    private TitleAnimation titleAnimation;
    private PlayerTitleAnimation playerTitleAnimation;
    private ClearInvType clearInvType = ClearInvType.DEFAULT;

    private boolean isClose = false;
    private boolean frozen = false;

    @Override
    public boolean isClose() {
        return this.isClose;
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

    public int getId() {
        return this.id;
    }

    public VInventory setId(int id) {
        this.id = id;
        return this;
    }

    protected void createInventory(String name) {
        this.createInventory(name, 54);
    }

    protected void createInventory(String name, int size) {
        this.guiName = name;
        this.guiNameSupplier = null;
        this.inventory = Bukkit.createInventory(this, size, name);
    }

    protected void createInventory(String name, InventoryType inventoryType) {
        this.guiName = name;
        this.guiNameSupplier = null;
        this.inventory = Bukkit.createInventory(this, inventoryType, name);
    }

    protected void createMetaInventory(String name, int size) {
        this.guiName = name;
        this.guiNameSupplier = null;
        this.inventory = this.plugin.getMetaUpdater().createInventory(name, size, this);
    }

    protected void createMetaInventory(String name, InventoryType inventoryType) {
        this.guiName = name;
        this.guiNameSupplier = null;
        this.inventory = this.plugin.getMetaUpdater().createInventory(name, inventoryType, this);
    }

    /**
     * Creates the inventory with a title already formatted. {@link #getGuiName()} gives the title as text, built from
     * {@code name} the first time it is asked for.
     */
    protected void createMetaInventory(@NotNull Component title, @NotNull Supplier<String> name, int size) {
        this.guiName = null;
        this.guiNameSupplier = name;
        this.inventory = this.paperMetaUpdater().createInventory(title, size, this);
    }

    /**
     * Creates the inventory with a title already formatted, as {@link #createMetaInventory(Component, Supplier, int)}.
     */
    protected void createMetaInventory(@NotNull Component title, @NotNull Supplier<String> name, @NotNull InventoryType inventoryType) {
        this.guiName = null;
        this.guiNameSupplier = name;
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
    public ItemButton addItem(int slot, ItemStack itemStack) {
        return this.addItem(false, slot, itemStack, true);
    }

    @Override
    public ItemButton addItem(boolean inPlayerInventory, int slot, ItemStack itemStack) {
        return this.addItem(inPlayerInventory, slot, itemStack, true);
    }

    @Override
    public ItemButton addItem(int slot, ItemStack itemStack, boolean enableAntiDupe) {
        return this.addItem(false, slot, itemStack, enableAntiDupe);
    }

    @Override
    public ItemButton addItem(boolean inPlayerInventory, int slot, ItemStack itemStack, boolean enableAntiDupe) {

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

        ItemButton button = new ItemButton(itemStack, slot, inPlayerInventory, this);

        boolean needCancel = false;
        for (MenuListener inventoryListener : this.plugin.getInventoryManager().getInventoryListeners()) {
            if (inventoryListener.addItem(this, inPlayerInventory, button, enableAntiDupe)) {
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

        if (this.isClose) return;

        ItemButton button = (inPlayerInventory ? this.playerInventoryItems : this.items).get(slot);
        if (button == null) return;

        ItemStack displayStack = itemStack.clone();

        if (Configuration.enableAntiDupe && enableAntiDupe) {
            displayStack = this.plugin.getDupeManager().protectItem(displayStack);
        }

        button.setDisplayItem(itemStack);

        boolean needCancel = false;
        for (MenuListener inventoryListener : this.plugin.getInventoryManager().getInventoryListeners()) {
            if (inventoryListener.updateItem(this, inPlayerInventory, button)) {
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
    public @NonNull Map<Integer, ItemButton> getItems() {
        return this.items;
    }

    @Nullable
    public ItemButton getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public @NonNull Map<Integer, ItemButton> getPlayerInventoryItems() {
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

    public String getGuiName() {
        if (this.guiName == null && this.guiNameSupplier != null) {
            this.guiName = this.guiNameSupplier.get();
            this.guiNameSupplier = null;
        }
        return this.guiName;
    }

    protected InventoryResult preOpenInventory(@NotNull MenuPlugin main, @NotNull MenuOpenRequest request) throws InventoryOpenException {

        this.request = request;
        this.page = request.page();
        this.player = request.player();
        this.plugin = main;

        return this.openInventory(main, request);
    }

    public abstract InventoryResult openInventory(@NotNull MenuPlugin main, @NotNull MenuOpenRequest request) throws InventoryOpenException;

    protected void onPreClose(InventoryCloseEvent event, MenuPlugin plugin, Player player) {
        this.isClose = true;
        if (this.playerTitleAnimation != null){
            this.playerTitleAnimation.stop();
        }
        this.onClose(event, plugin, player);
    }

    protected void onClose(InventoryCloseEvent event, MenuPlugin plugin, Player player) {
    }

    protected void onInventorySwitch(InventoryCloseEvent event, Player player, VInventory newInventoryEngine) {
        this.onPreClose(event, this.plugin, player);
    }

    protected void onDrag(InventoryDragEvent event, MenuPlugin plugin, Player player) {
    }

    public @NonNull MenuPlugin getPlugin() {
        return this.plugin;
    }

    public void setPlugin(MenuPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    protected VInventory clone() {
        try {
            return this.getClass().newInstance();
        } catch (InstantiationException | IllegalAccessException e) {
            Logger.error(e);
        }
        return null;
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
    public void setTitleAnimation(TitleAnimation animation){
        this.titleAnimation = animation;
    }

    @Override
    public TitleAnimation getTitleAnimation(){
        return this.titleAnimation;
    }

    @Override
    public void setClearInvType(ClearInvType clearInvType) {
        if (clearInvType == null) return;
        this.clearInvType = clearInvType;
    }

    @Override
    public ClearInvType getClearInvType() {
        return this.clearInvType;
    }

    @Override
    public void setClickLimiterEnabled(boolean enabled) {
        this.isClickLimiterEnabled = enabled;
    }

    @Override
    public boolean isClickLimiterEnabled() {
        return this.isClickLimiterEnabled;
    }

    public void onInventoryClick(InventoryClickEvent event, MenuPlugin plugin, Player player) {

    }
}
