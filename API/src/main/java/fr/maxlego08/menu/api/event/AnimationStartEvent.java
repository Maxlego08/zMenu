package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.animation.slot.Animation;
import fr.maxlego08.menu.api.animation.slot.AnimationPlayback;
import fr.maxlego08.menu.api.menu.view.MenuView;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Called before an animation starts playing on an inventory.
 *
 * <p>Cancelling it stops the animation from playing at all; the inventory is displayed complete, as
 * if it had none.</p>
 */
public class AnimationStartEvent extends CancelledMenuEvent {

    private final Player player;
    private final MenuView inventory;
    private final Animation animation;
    private final AnimationPlayback playback;
    private boolean freeze;

    /**
     * Creates the event.
     *
     * @param player    the player viewing the inventory
     * @param inventory the inventory the animation will play on
     * @param animation the animation about to start
     * @param playback  the playback about to start
     * @param freeze    whether the inventory ignores clicks while the animation plays
     */
    public AnimationStartEvent(@NotNull Player player, @NotNull MenuView inventory,
                               @NotNull Animation animation, @NotNull AnimationPlayback playback, boolean freeze) {
        this.player = player;
        this.inventory = inventory;
        this.animation = animation;
        this.playback = playback;
        this.freeze = freeze;
    }

    /**
     * Returns the player viewing the inventory.
     *
     * @return the player
     */
    @Contract(pure = true)
    @NotNull
    public Player getPlayer() {
        return this.player;
    }

    /**
     * Returns the inventory the animation will play on.
     *
     * @return the menu view
     */
    @Contract(pure = true)
    @NotNull
    public MenuView getInventory() {
        return this.inventory;
    }

    /**
     * Returns the animation about to start.
     *
     * @return the animation
     */
    @Contract(pure = true)
    @NotNull
    public Animation getAnimation() {
        return this.animation;
    }

    /**
     * Returns the playback about to start.
     *
     * @return the playback
     */
    @Contract(pure = true)
    @NotNull
    public AnimationPlayback getPlayback() {
        return this.playback;
    }

    /**
     * Returns whether the inventory will ignore clicks while the animation plays.
     *
     * @return whether the inventory will ignore clicks while the animation plays
     */
    @Contract(pure = true)
    public boolean isFreeze() {
        return this.freeze;
    }

    /**
     * Changes whether the inventory ignores clicks while the animation plays.
     *
     * @param freeze true to freeze it
     */
    public void setFreeze(boolean freeze) {
        this.freeze = freeze;
    }
}
