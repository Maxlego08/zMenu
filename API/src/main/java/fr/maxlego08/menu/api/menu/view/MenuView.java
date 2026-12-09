package fr.maxlego08.menu.api.menu.view;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.animation.slot.Animation;
import fr.maxlego08.menu.api.animation.slot.AnimationPlayback;
import fr.maxlego08.menu.api.animation.title.PlayerTitleAnimation;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenCause;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import fr.maxlego08.menu.api.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * A menu shown to one player: the window, the items placed in it and in the player inventory, and the state of the
 * buttons. One view per opening; opening a menu again (another page, a refresh) builds a new view.
 *
 * @since 1.2.0.0 (was {@code InventoryEngine} and {@code BaseInventory})
 */
public interface MenuView extends InventoryHolder {

    @Contract(pure = true)
    @NotNull
    MenuPlugin getPlugin();

    @Contract(pure = true)
    @Nullable
    Player getPlayer();

    /**
     * @return where this view is in its life
     */
    @Contract(pure = true)
    @NotNull
    ViewState state();

    /**
     * @return true once the view is closed: its tasks are stopped and its close actions ran
     */
    @Contract(pure = true)
    default boolean isClosed() {
        return this.state() == ViewState.CLOSED;
    }

    /**
     * Returns whether this inventory currently ignores every click, for instance while its opening
     * animation plays.
     *
     * @return true if the inventory is frozen
     */
    default boolean isFrozen() {
        return false;
    }

    /**
     * @return the request this view was opened with, null before it is opened
     */
    @Contract(pure = true)
    @Nullable
    MenuOpenRequest getOpenRequest();

    /**
     * @return the menus the player came through before this one, as they were when this view was opened; the
     * player's {@link fr.maxlego08.menu.api.menu.session.MenuSession} holds the live history
     */
    @Contract(pure = true)
    @NotNull
    MenuHistory getHistory();

    /**
     * @return why this view was opened
     */
    @Contract(pure = true)
    @NotNull
    OpenCause getOpenCause();

    @Contract(pure = true)
    @Nullable
    Menu getMenuInventory();

    @Contract(pure = true)
    int getPage();

    @Contract(pure = true)
    int getMaxPage();

    @Contract(pure = true)
    @NotNull
    Component getTitle();

    @Contract(pure = true)
    @NotNull
    Inventory getInventory();

    /**
     * Places an item in a slot of this view.
     *
     * @return the placed item, or {@code null} when the item is {@code null} or this view is already closed
     */
    @Contract("_, null -> null")
    @Nullable
    PlacedItem addItem(int slot, @Nullable ItemStack itemStack);

    /**
     * Places an item in a slot of this view.
     *
     * @return the placed item, or {@code null} when the item is {@code null} or this view is already closed
     */
    @Contract("_, null, _ -> null")
    @Nullable
    PlacedItem addItem(int slot, @Nullable ItemStack itemStack, boolean enableAntiDupe);

    /**
     * Places an item in a slot of this view.
     *
     * @return the placed item, or {@code null} when the item is {@code null} or this view is already closed
     */
    @Contract("_, _, null -> null")
    @Nullable
    PlacedItem addItem(boolean inPlayerInventory, int slot, @Nullable ItemStack itemStack);

    /**
     * Places an item in a slot of this view.
     *
     * @return the placed item, or {@code null} when the item is {@code null} or this view is already closed
     */
    @Contract("_, _, null, _ -> null")
    @Nullable
    PlacedItem addItem(boolean inPlayerInventory, int slot, @Nullable ItemStack itemStack, boolean enableAntiDupe);

    void removeItem(int slot);

    void removePlayerItem(int slot);

    void clearItem();

    @Contract(pure = true)
    @NotNull
    Map<Integer, PlacedItem> getItems();

    @Contract(pure = true)
    @NotNull
    Map<Integer, PlacedItem> getPlayerInventoryItems();

    @Contract(pure = true)
    boolean isDisableClick();

    void setDisableClick(boolean disableClick);

    @Contract(pure = true)
    boolean isDisablePlayerInventoryClick();

    void setDisablePlayerInventoryClick(boolean disablePlayerInventoryClick);

    @Contract(pure = true)
    @NotNull
    List<Button> getButtons();

    void buildButton(@Nullable Button button, @NotNull Placeholders placeholders);

    void displayButton(@NotNull Button button, @NotNull Placeholders placeholders);

    void displayFinalButton(@NotNull Button button, @NotNull Placeholders placeholders, int... slots);

    /**
     * Stops what refreshes a slot (its update timer, its idle animation) and forgets its last rendered text, before
     * the button there is built again.
     *
     * @param slot the slot, in the menu or in the player inventory
     */
    void cancel(@NotNull SlotRef slot);

    /**
     * @param slot a slot of the menu
     * @see #cancel(SlotRef)
     */
    default void cancel(int slot) {
        this.cancel(SlotRef.menu(slot));
    }

    /**
     * @return the title animation of the menu, null for none
     */
    @Contract(pure = true)
    @Nullable
    TitleAnimation getTitleAnimation();

    /**
     * @return the running title animation of this view, set by the plugin that plays it
     */
    @Nullable
    PlayerTitleAnimation getPlayerTitleAnimation();

    void setPlayerTitleAnimation(@Nullable PlayerTitleAnimation playerTitleAnimation);

    @Contract(pure = true)
    @NotNull
    ClearInventoryMode getClearInventoryMode();

    /**
     * Reads a setting for this view: the value its menu (or one of its patterns) sets in its {@code settings} section,
     * else the current value of the setting's file.
     *
     * @param setting a setting declared {@code menuOverridable()}: one of {@code ZMenuSettings}, or of a schema an addon
     *                registered with {@code SettingsService#register}
     * @return the value that applies to this view
     */
    @Contract(pure = true)
    @NotNull
    <T> T setting(@NotNull Setting<T> setting);

    /**
     * Closes this view: stops its tasks, gives the player inventory back when needed and runs the close actions, once
     * whatever the number of calls. It does not close the window: a view is closed when the window closes, the player
     * switches to another menu, dies or quits.
     *
     * @param reason why the view closes
     * @return true when this call closed the view, false when it was already closed
     */
    boolean close(@NotNull CloseReason reason);

    /**
     * Plays an animation on this inventory, now.
     *
     * <p>{@link AnimationPlayback#OVERLAY} draws the temporary items of the animation over the menu
     * without hiding anything, which is what an already open inventory usually wants;
     * {@link AnimationPlayback#REVEAL} hides the buttons and reveals them again, as opening the menu
     * does. An overlay does not freeze the inventory, a reveal freezes it if the animation says so.</p>
     *
     * <p>Only one animation plays at a time: starting another finishes the one in progress at once
     * rather than queueing behind it.</p>
     *
     * @param animation the animation to play
     * @param playback  how to play it
     * @return how long the animation lasts, in milliseconds, or 0 if nothing was played
     */
    default long playAnimation(@NotNull Animation animation, @NotNull AnimationPlayback playback) {
        return 0;
    }

    /**
     * Plays an animation on this inventory, deciding whether it freezes the inventory.
     *
     * @param animation the animation to play
     * @param playback  how to play it
     * @param freeze    whether the inventory ignores clicks until the animation is over
     * @return how long the animation lasts, in milliseconds, or 0 if nothing was played
     */
    default long playAnimation(@NotNull Animation animation, @NotNull AnimationPlayback playback, boolean freeze) {
        return 0;
    }

    /**
     * Finishes the animation currently playing, applying everything that is left at once.
     */
    default void stopAnimation() {
    }

    /**
     * Runs something once the closing animation of this inventory is over.
     *
     * <p>This is how a menu closes itself gracefully. The window is not closed while the animation
     * plays, because it cannot be: a client that has closed its inventory cannot be told to wait.
     * Nothing has closed it yet, so the menu simply stays open until the buttons have been taken
     * away, and only then does {@code whenDone} run.</p>
     *
     * <p>It is only for a close the menu decides on, such as a {@code close} action or a switch to
     * another menu. A player pressing escape closes the window immediately, and nothing can hold
     * it open, so {@code whenDone} runs at once when there is no closing animation to play, when
     * the inventory is already closed, or when the animation refuses to play.</p>
     *
     * @param whenDone what to run once the menu is ready to go away. It runs at most once, and is
     *                 skipped when the player closed the window themselves while it played
     */
    default void closeWithAnimation(@NotNull Runnable whenDone) {
        whenDone.run();
    }
}
