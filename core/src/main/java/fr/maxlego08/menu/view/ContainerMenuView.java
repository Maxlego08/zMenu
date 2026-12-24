package fr.maxlego08.menu.view;

import fr.maxlego08.menu.ZInventoryManager;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.animation.slot.Animation;
import fr.maxlego08.menu.api.animation.slot.AnimationPlayback;
import fr.maxlego08.menu.api.animation.slot.AnimationSlots;
import fr.maxlego08.menu.api.animation.title.PlayerTitleAnimation;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.exception.InventoryOpenException;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenCause;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import fr.maxlego08.menu.api.menu.type.ChestMenu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.type.FillItem;
import fr.maxlego08.menu.api.menu.view.*;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.click.PendingUse;
import fr.maxlego08.menu.common.utils.TitleCentering;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.maxlego08.menu.zcore.utils.PerformanceDebug;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TextTemplate;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.*;

/**
 * @author Maxlego08
 */
public class ContainerMenuView extends BaseMenuView implements MenuView {

    final SlotStates slotStates = new SlotStates();
    private final ButtonRenderer renderer = new ButtonRenderer(this);
    final SlotAnimator slotAnimator = new SlotAnimator(this);
    final IdleAnimator idleAnimator = new IdleAnimator(this);

    volatile Placeholders openPlaceholders = new Placeholders();
    PerformanceDebug perfDebug;
    private volatile Player targetPlayer;
    ContainerMenu inventory;
    private List<Button> buttons = Collections.emptyList();
    private int maxPage = 1;
    volatile RenderPlan renderPlan;
    private volatile Runnable whenRendered;
    private volatile Runnable whenFailed;
    private @Nullable PendingUse pendingUse;

    /**
     * What animations drew in the player inventory through a listener (a mode that only hides it), by player slot: the
     * real inventory does not hold it, the animations read it from here. Null when an animation emptied the slot. Only
     * used on the player's thread, like the animations.
     */
    private final Map<Integer, ItemStack> drawnByListeners = new HashMap<>();

    List<Button> updatedButtons = Collections.emptyList();

    @Override
    public InventoryResult openInventory(@NotNull MenuPlugin main, @NotNull MenuOpenRequest request) throws InventoryOpenException {

        Player player = request.player();
        int page = request.page();
        if (!(request.menu() instanceof ContainerMenu containerMenu)) return InventoryResult.ERROR;
        this.inventory = containerMenu;
        if (main instanceof ZMenuPlugin zMenuPlugin) zMenuPlugin.getDupeAlertService().rememberMenu(this.getMarker(), containerMenu.key());
        this.perfDebug = PerformanceDebug.create("inventory:" + this.inventory.getFileName());

        this.perfDebug.start("openInventory.permissionCheck");
        InventoryResult result = this.inventory.openInventory(player, this);
        this.perfDebug.end();
        if (result != InventoryResult.SUCCESS) {
            return result;
        }

        Collection<Pattern> patterns = this.inventory.getPatterns();

        this.perfDebug.start("openInventory.getMaxPage");
        this.maxPage = Math.max(1, this.inventory.maxPage(player));
        this.perfDebug.end();

        List<Button> computedButtons = new ArrayList<>();
        this.perfDebug.start("openInventory.sortPatterns");
        for (Pattern pattern : patterns) {
            computedButtons.addAll(this.inventory.patternButtonsOn(pattern, page));
        }
        this.perfDebug.end();

        this.perfDebug.start("openInventory.sortButtons");
        computedButtons.addAll(this.inventory.buttonsOn(page));
        this.perfDebug.end();
        this.buttons = computedButtons;

        List<Button> clickableUpdates = new ArrayList<>();
        boolean async = false;
        int idleButtons = 0;
        for (Button button : computedButtons) {
            if (button.updateOnClick()) {
                clickableUpdates.add(button);
            }
            if (button.getIdleAnimation() != null) {
                idleButtons++;
            }
            if (!async && button.isOpenAsync()) {
                async = true;
            }
        }
        this.updatedButtons = clickableUpdates;
        this.idleAnimator.useSharedTimer(idleButtons > 0 && idleButtons >= Configuration.sharedIdleTimerThreshold);
        ((ZInventoryManager) this.plugin.getInventoryManager()).session(player).opened(this.inventory, this, page, this.maxPage, request.history(), request.data());

        if (!async) {
            this.render(player, page, null);
            this.slotAnimator.playOpenAnimation();
            this.perfDebug.printSummary();
            return InventoryResult.SUCCESS;
        }

        RenderPlan plan = new RenderPlan();
        this.renderPlan = plan;
        var scheduler = this.plugin.getScheduler();
        scheduler.runAsync(w -> {
            try {
                this.render(player, page, plan);
            } catch (RuntimeException exception) {
                this.renderPlan = null;
                Logger.error(exception);
                this.failOpening(player);
                return;
            }
            scheduler.runAtEntity(player, w2 -> this.applyRenderPlan(plan));
        });
        return InventoryResult.SUCCESS_ASYNC;
    }

    /**
     * Sets what shows the view to the player once an asynchronous opening has been applied.
     */
    void whenRendered(@NotNull Runnable whenRendered) {
        this.whenRendered = whenRendered;
    }

    /**
     * Sets what undoes the opening when an asynchronous opening ends without showing the view, run on the player's
     * thread.
     */
    void whenFailed(@NotNull Runnable whenFailed) {
        this.whenFailed = whenFailed;
    }

    /**
     * Sets the use the opening costs, when an item opens the menu.
     */
    void pendingUse(@Nullable PendingUse pendingUse) {
        this.pendingUse = pendingUse;
    }

    /**
     * Takes the use, once the menu accepted the player and before their inventory is emptied.
     *
     * @return false when it cannot be taken: the menu must not open
     */
    public boolean takeUse() {
        return this.pendingUse == null || this.pendingUse.take();
    }

    private void failOpening(Player player) {
        Runnable failed = this.whenFailed;
        if (failed != null) this.plugin.getScheduler().runAtEntity(player, task -> failed.run());
    }

    /**
     * Builds the view: the open placeholders, the title, the fill items and the buttons. With a plan, this runs off the
     * player's thread and every write goes in the plan; without, it writes as it goes.
     */
    private void render(Player player, int page, @Nullable RenderPlan plan) {
        Placeholders placeholders = new Placeholders();
        this.openPlaceholders = placeholders;
        this.targetPlayer = null;

        placeholders.register("page", String.valueOf(page));
        placeholders.register("maxPage", String.valueOf(this.maxPage));
        placeholders.register("max-page", String.valueOf(this.maxPage));
        OpenData data = this.request == null ? OpenData.empty() : this.request.data();
        if (!data.values().isEmpty()) placeholders.registerRawLookup(OpenData.PLACEHOLDER_PREFIX, data.values()::get);

        this.perfDebug.start("openInventory.onInventoryOpen");
        for (Button button : this.buttons) {
            button.onInventoryOpen(player, this, placeholders);
        }
        this.perfDebug.end();

        this.perfDebug.start("openInventory.resolveInventoryName");
        Template inventoryName = this.inventory.getNameTemplate(MenuContext.of(this, player, null, placeholders, MenuTrigger.OPEN));
        Component renderedTitle = inventoryName.render(placeholders.values(), this.getTargetPlayer());
        Component title = this.centersTitle() ? TitleCentering.center(renderedTitle) : renderedTitle;
        this.perfDebug.end();

        this.perfDebug.start("openInventory.fillItems");
        FillItem fillItem = this.inventory.fillItem();
        ItemStack builtFill = fillItem == null ? null : fillItem.item().build(player, fillItem.useCache());
        this.perfDebug.end();

        Runnable createInventory = () -> {
            this.perfDebug.start("openInventory.createMetaInventory");
            if (this.inventory.getType() == InventoryType.CHEST && this.inventory instanceof ChestMenu chestMenu) {
                super.createMetaInventory(title, chestMenu.size());
            } else {
                super.createMetaInventory(title, this.inventory.getType());
            }
            this.perfDebug.end();

            if (builtFill == null) return;
            int size = super.getInventory().getSize();
            for (int slot = 0; slot < size; slot++) {
                this.addItem(slot, builtFill.clone());
            }
        };
        if (plan == null) createInventory.run();
        else plan.add(createInventory);

        for (Button button : this.buttons) {
            this.perfDebug.start("buildButton." + button.getName());
            this.buildButton(button, placeholders);
            this.perfDebug.end();
        }
    }

    /**
     * Writes what an asynchronous opening prepared and shows the view, on the player's thread. Nothing is written when
     * the view was closed, or the player left, in the meantime. When writing fails, the opening is undone like when
     * building it fails.
     */
    private void applyRenderPlan(RenderPlan plan) {
        this.renderPlan = null;
        Player player = this.player;
        if (player == null) return;
        Runnable failed = this.whenFailed;
        if (this.isClosed() || !player.isOnline()) {
            if (failed != null) failed.run();
            return;
        }

        try {
            plan.apply();
        } catch (RuntimeException exception) {
            Logger.error(exception);
            if (failed != null) failed.run();
            return;
        }
        this.slotAnimator.playOpenAnimation();
        this.perfDebug.printSummary();

        Runnable show = this.whenRendered;
        if (show != null) show.run();
    }

    @Override
    public void postOpen(@NotNull MenuPlugin plugin, @NotNull MenuOpenRequest request) {
        this.markOpen();
        this.inventory.postOpenInventory(request.player(), this);
    }

    @Override
    protected void onClosed(@NotNull CloseReason reason) {
        this.stopScheduledTasks();
        Player player = this.getPlayer();
        if (this.inventory == null || player == null) return;
        this.inventory.closeInventory(player, this, reason);
        this.buttons.forEach(button -> button.onInventoryClose(player, this));
    }

    @Override
    protected boolean isPreventClose() {
        return this.inventory != null && this.inventory.isPreventClose();
    }

    private boolean centersTitle() {
        return this.inventory != null && this.inventory.isCenterName() && TitleCentering.supports(this.inventory.getType());
    }

    @Override
    public void setPlayerTitleAnimation(@Nullable PlayerTitleAnimation playerTitleAnimation) {
        if (playerTitleAnimation != null && this.centersTitle()) playerTitleAnimation.setFrameTransformer(TitleCentering::center);
        super.setPlayerTitleAnimation(playerTitleAnimation);
    }

    @Override
    public @Nullable TitleAnimation getTitleAnimation() {
        return this.inventory == null ? null : this.inventory.getTitleAnimation();
    }

    @Override
    public @NotNull ClearInventoryMode getClearInventoryMode() {
        return this.inventory == null ? ClearInventoryMode.DEFAULT : this.inventory.getClearInventoryMode();
    }

    @Override
    protected @NotNull MenuSettings menuSettings() {
        return this.inventory == null ? MenuSettings.EMPTY : this.inventory.getEffectiveSettings();
    }

    public void stopScheduledTasks() {
        this.idleAnimator.stop();

        this.slotAnimator.stopRunning();
        this.slotStates.clear();
    }

    @Override
    protected void onDrag(InventoryDragEvent event, MenuPlugin plugin, Player player) {
        this.buttons.forEach(button -> button.onDrag(event, player, this));
    }

    @Override
    public void onInventoryClick(InventoryClickEvent event, MenuPlugin plugin, Player player) {
        this.buttons.forEach(button -> button.onInventoryClick(event, player, this));
    }

    @Override
    public void buildButton(Button button, @NonNull Placeholders placeholders) {
        this.renderer.buildButton(button, placeholders);
    }

    @Override
    public void displayButton(@NotNull Button button, @NotNull Placeholders placeholders) {
        this.renderer.displayButton(button, placeholders);
    }

    @Override
    public void displayFinalButton(@NotNull Button button, @NotNull Placeholders placeholders, int... slots) {
        this.renderer.displayFinalButton(button, placeholders, slots);
    }

    @Override
    public long playAnimation(@NotNull Animation animation, @NotNull AnimationPlayback playback) {
        return this.slotAnimator.playAnimation(animation, playback);
    }

    @Override
    public long playAnimation(@NotNull Animation animation, @NotNull AnimationPlayback playback, boolean freeze) {
        return this.slotAnimator.playAnimation(animation, playback, freeze);
    }

    @Override
    public void stopAnimation() {
        this.slotAnimator.stopAnimation();
    }

    @Override
    public void closeWithAnimation(@NotNull Runnable whenDone) {
        this.allowClose();
        this.slotAnimator.closeWithAnimation(whenDone);
    }

    /**
     * The slot an animation uses for a slot of the menu, or of the player inventory.
     */
    int toAnimationSlot(boolean playerInventory, int slot) {
        return playerInventory ? AnimationSlots.fromPlayer(this.inventorySize(), slot) : slot;
    }

    /**
     * The contents the animation is laid out over: the menu, then the player inventory as it is
     * displayed under it. A player slot showing a button reads the button, not the real item a mode that only hides the
     * inventory keeps under it.
     */
    ItemStack[] readAnimationSlotItems() {
        int size = this.inventorySize();
        ItemStack[] contents = new ItemStack[AnimationSlots.totalSize(size)];

        ItemStack[] menu = this.getInventory().getContents();
        System.arraycopy(menu, 0, contents, 0, Math.min(menu.length, size));

        if (this.player != null) {
            ItemStack[] player = this.player.getInventory().getContents();
            for (int slot = 0; slot < Math.min(player.length, AnimationSlots.PLAYER_SIZE); slot++) {
                contents[AnimationSlots.fromPlayer(size, slot)] = this.shownInPlayerSlot(slot, player[slot]);
            }
        }
        return contents;
    }

    /**
     * @return what the player sees in a slot of their inventory: what a listener last drew there, the button placed
     * there, or the real item
     */
    private ItemStack shownInPlayerSlot(int playerSlot, ItemStack real) {
        if (this.drawnByListeners.containsKey(playerSlot)) return this.drawnByListeners.get(playerSlot);
        PlacedItem button = this.playerInventoryItems.get(playerSlot);
        if (button != null && button.getDisplayItem() != null) return button.getDisplayItem();
        return real;
    }

    /**
     * Reads a slot of the animation space, from whichever inventory it belongs to.
     */
    ItemStack getAnimationSlotItem(int slot) {
        int size = this.inventorySize();

        if (!AnimationSlots.isPlayer(size, slot)) return this.getInventory().getItem(slot);
        if (this.player == null) return null;
        int playerSlot = AnimationSlots.toPlayer(size, slot);
        if (this.drawnByListeners.containsKey(playerSlot)) return this.drawnByListeners.get(playerSlot);
        return this.player.getInventory().getItem(playerSlot);
    }

    /**
     * Writes to a slot of the animation space, in whichever inventory it belongs to.
     *
     * <p>In the player inventory a {@link MenuListener} can show it itself ({@link MenuListener#onAnimatePlayerSlot}): a
     * mode that only hides the inventory draws it with packets over the real item. Otherwise an animation only draws
     * over menu items: a slot holding a real item of the player (put there while the animation plays) is left alone,
     * and what it draws is always marked as this view's, so a frame or an item revealed again can never become a real
     * item. In the menu, with {@code enable-anti-dupe}, what it draws is marked too, like the buttons it covers.</p>
     */
    void setAnimationSlotItem(int slot, ItemStack itemStack) {
        int size = this.inventorySize();

        if (!AnimationSlots.isPlayer(size, slot)) {
            boolean mark = Configuration.enableAntiDupe && this.isRealItem(itemStack);
            this.getInventory().setItem(slot, mark ? this.markItem(itemStack.clone()) : itemStack);
            return;
        }
        if (this.player == null || this.isLeaving()) return;

        int playerSlot = AnimationSlots.toPlayer(size, slot);
        boolean shown = false;
        for (MenuListener listener : this.plugin.getInventoryManager().getInventoryListeners()) {
            if (listener.onAnimatePlayerSlot(this, playerSlot, itemStack)) shown = true;
        }
        if (shown) {
            this.drawnByListeners.put(playerSlot, itemStack);
            return;
        }
        if (this.isRealItem(this.player.getInventory().getItem(playerSlot))) return;
        ItemStack drawn = this.isRealItem(itemStack) ? this.markItem(itemStack.clone()) : itemStack;
        this.player.getInventory().setItem(playerSlot, drawn);
    }

    @Override
    public PlacedItem addItem(boolean inPlayerInventory, int slot, ItemStack itemStack, boolean enableAntiDupe) {
        PlacedItem button = super.addItem(inPlayerInventory, slot, itemStack, enableAntiDupe);
        if (button == null || itemStack == null) return button;

        int animationSlot = this.toAnimationSlot(inPlayerInventory, slot);

        this.slotAnimator.revealLater(animationSlot, itemStack);
        return button;
    }

    @Override
    public @NotNull OpenCause getOpenCause() {
        return this.request == null ? OpenCause.OPEN : this.request.cause();
    }

    @Override
    public void cancel(@NotNull SlotRef slot) {
        int index = this.toAnimationSlot(slot.playerInventory(), slot.index());
        SlotState state = this.slotStates.find(index);
        if (state != null) state.reset();

        this.idleAnimator.cancel(index);
    }

    public @NotNull PerformanceDebug getPerformanceDebug() {
        return this.perfDebug != null ? this.perfDebug : PerformanceDebug.disabled();
    }

    @Override
    public Menu getMenuInventory() {
        return this.inventory;
    }

    @Override
    public @NotNull MenuHistory getHistory() {
        return this.request == null ? MenuHistory.empty() : this.request.history();
    }

    int inventorySize() {
        return this.inventory instanceof ContainerMenu containerInventory ? containerInventory.size() : 9;
    }

    @Override
    public int getMaxPage() {
        return this.maxPage;
    }

    @Override
    public @NonNull List<Button> getButtons() {
        return this.buttons;
    }

    /**
     * The player the items are built for ({@code target-player-name-placeholder}), resolved once per opening and kept
     * while they stay online; the viewer when there is none.
     */
    Player getTargetPlayer() {
        Player cached = this.targetPlayer;
        if (cached != null && cached.isOnline()) return cached;
        Player resolved = this.resolveTargetPlayer();
        this.targetPlayer = resolved;
        return resolved;
    }

    private Player resolveTargetPlayer() {
        if (this.inventory == null || this.player == null) {
            return this.player;
        }
        TextTemplate targetPlaceholder = this.inventory.getTargetPlayerNameTemplate();
        if (targetPlaceholder == null || targetPlaceholder.source().isEmpty()) {
            return this.player;
        }
        String targetName = targetPlaceholder.render(this.openPlaceholders.values(), this.player);
        if (targetName == null || targetName.isEmpty()) {
            return this.player;
        }
        Player targetPlayer = Bukkit.getPlayer(targetName);
        return targetPlayer != null ? targetPlayer : this.player;
    }
}
