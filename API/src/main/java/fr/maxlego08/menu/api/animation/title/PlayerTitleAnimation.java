package fr.maxlego08.menu.api.animation.title;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.scheduler.MenuTask;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.robie.minimessageflow.Placeholder;
import fr.robie.minimessageflow.Template;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * A title animation playing for one player in one open inventory: it sends the frames of its
 * {@link TitleAnimationSettings} as the inventory title, on the player's scheduler, and resends the items as configured.
 * Implementations send the title and the items to the client, usually through packets.
 */
public abstract class PlayerTitleAnimation {

    private final MenuPlugin plugin;
    /**
     * The id of the client-side inventory container the title is sent to.
     */
    protected final int inventoryId;
    /**
     * Converts components to MiniMessage text for {@link #sendTitle(Player, Component)}.
     */
    protected MetaUpdater metaUpdater;

    /**
     * The type of the inventory.
     */
    protected final InventoryType inventoryType;
    /**
     * The size of the inventory, in slots.
     */
    protected final int size;

    /**
     * The frames, timing and behaviour of the animation.
     */
    protected final TitleAnimationSettings settings;

    /**
     * The index of the next frame to send.
     */
    protected int currentIndex = 0;
    /**
     * How many times every frame has been sent.
     */
    protected int currentCycle = 0;
    /**
     * Whether the animation is playing.
     */
    protected boolean isStarted = false;

    /**
     * The timer sending the frames, or {@code null} before {@link #start(Player, List)}.
     */
    protected MenuTask task;

    private volatile UnaryOperator<Component> frameTransformer = UnaryOperator.identity();

    /**
     * Creates the animation.
     *
     * @param plugin      zMenu
     * @param settings    the frames, timing and behaviour
     * @param inventoryId the id of the client-side inventory container
     * @param type        the type of the inventory
     * @param size        the size of the inventory, in slots
     */
    protected PlayerTitleAnimation(@NotNull MenuPlugin plugin, @NotNull TitleAnimationSettings settings, int inventoryId, InventoryType type, int size) {
        this.plugin = plugin;
        this.settings = settings;
        this.inventoryId = inventoryId;
        this.inventoryType = type;
        this.size = size;
        this.metaUpdater = this.plugin.getMetaUpdater();
    }

    /**
     * Starts sending the frames on the player's scheduler. Does nothing if there are no frames. After the configured
     * number of cycles the animation stops, sending the items first if {@code show-items-after-animation} is on.
     *
     * @param player            the player viewing the inventory
     * @param inventoryContents the items of the inventory, sent again as configured
     */
    public void start(@NotNull Player player, @NotNull List<ItemStack> inventoryContents) {
        if (this.settings.frames().isEmpty()) {
            return;
        }
        this.currentCycle = 0;
        this.currentIndex = 0;
        this.task = this.plugin.getScheduler().runAtEntityTimer(player, () -> {
            if (this.currentIndex >= this.settings.frames().size()) {
                this.currentIndex = 0;
                this.currentCycle++;
                if (this.settings.cycles() > 0 && this.currentCycle >= this.settings.cycles()) {
                    if (this.settings.showItemsAfterAnimation()) {
                        this.sendInventoryContent(player, inventoryContents);
                    }
                    this.stop();
                    return;
                }
            }
            Template frame = this.settings.frames().templates().get(this.currentIndex++);
            this.sendTitle(player, this.frameTransformer.apply(frame.render(Placeholder.empty(), player)));
            if (!this.settings.showItemsAfterAnimation()) {
                if (this.settings.itemUpdateInterval() > 0 && this.currentIndex % this.settings.itemUpdateInterval() == 0) {
                    this.sendInventoryContent(player, inventoryContents);
                }
            }
        }, this.settings.initialDelay(), this.settings.interval(), this.settings.timeUnit());
        this.isStarted = true;
    }

    /**
     * Sets a change made to every frame once it is rendered, before it is sent. The view of a menu whose title is
     * centered uses it to center the frames, when the animation is given to
     * {@link fr.maxlego08.menu.api.menu.view.MenuView#setPlayerTitleAnimation}.
     *
     * @param frameTransformer gives the frame to send from the rendered one
     * @since 1.2.0.0
     */
    public void setFrameTransformer(@NotNull UnaryOperator<Component> frameTransformer) {
        this.frameTransformer = Objects.requireNonNull(frameTransformer, "frameTransformer");
    }

    /**
     * Cancels the timer and resets the frame index.
     */
    public void stop() {
        if (this.task != null) {
            this.task.cancel();
        }
        this.isStarted = false;
        this.currentIndex = 0;
    }

    /**
     * Sends a frame as the title of the open inventory.
     *
     * @param player the player
     * @param title  the frame, as MiniMessage text
     */
    public abstract void sendTitle(@NotNull Player player, @NotNull String title);

    /**
     * Sends a frame already formatted. By default as MiniMessage text through {@link #sendTitle(Player, String)};
     * an animation that can send a component overrides it.
     *
     * @param player the player
     * @param title  the frame
     */
    public void sendTitle(@NotNull Player player, @NotNull Component title) {
        this.sendTitle(player, this.metaUpdater.getMiniMessage(title));
    }

    /**
     * Sends the items of the inventory again, since a title change clears them on the client.
     *
     * @param player            the player
     * @param inventoryContents the items of the inventory
     */
    public abstract void sendInventoryContent(@NotNull Player player, @NotNull List<ItemStack> inventoryContents);

    /**
     * Returns the index of the next frame to send.
     *
     * @return the frame index
     */
    public int getCurrentIndex() {
        return this.currentIndex;
    }

    /**
     * Returns zMenu.
     *
     * @return the plugin
     */
    @Contract(pure = true)
    public @NotNull MenuPlugin getPlugin() {
        return this.plugin;
    }

    /**
     * Returns the id of the client-side inventory container.
     *
     * @return the container id
     */
    @Contract(pure = true)
    public int getInventoryId() {
        return this.inventoryId;
    }

    /**
     * Returns the component converter.
     *
     * @return the meta updater
     */
    @Contract(pure = true)
    public @NotNull MetaUpdater getMetaUpdater() {
        return this.metaUpdater;
    }

    /**
     * Returns the type of the inventory.
     *
     * @return the inventory type
     */
    @Contract(pure = true)
    public @NotNull InventoryType getInventoryType() {
        return this.inventoryType;
    }

    /**
     * Returns the size of the inventory.
     *
     * @return the size, in slots
     */
    @Contract(pure = true)
    public int getSize() {
        return this.size;
    }

    /**
     * Returns the settings of the animation.
     *
     * @return the settings
     */
    @Contract(pure = true)
    public @NotNull TitleAnimationSettings getSettings() {
        return this.settings;
    }

    /**
     * Returns how many times every frame has been sent.
     *
     * @return the completed cycles
     */
    @Contract(pure = true)
    public int getCurrentCycle() {
        return this.currentCycle;
    }

    /**
     * Returns whether the animation is playing.
     *
     * @return true between {@link #start(Player, List)} and {@link #stop()}
     */
    @Contract(pure = true)
    public boolean isStarted() {
        return this.isStarted;
    }

    /**
     * Returns the timer sending the frames.
     *
     * @return the task, or {@code null} if never started
     */
    @Contract(pure = true)
    public @Nullable MenuTask getTask() {
        return this.task;
    }
}
