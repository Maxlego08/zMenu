package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.animation.slot.Animation;
import fr.maxlego08.menu.api.animation.slot.AnimationPlayback;
import fr.maxlego08.menu.api.menu.view.MenuView;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Called once an animation is over, whether it played to its end or was finished early because
 * another one started, the inventory closed or the server stopped.
 */
public class AnimationEndEvent extends MenuEvent {

    private final Player player;
    private final MenuView inventory;
    private final Animation animation;
    private final AnimationPlayback playback;
    private final boolean completed;

    /**
     * Creates the event.
     *
     * @param player    the player viewing the inventory
     * @param inventory the inventory the animation played on
     * @param animation the animation that ended
     * @param playback  the playback that ended
     * @param completed true if the animation reached its end on its own
     */
    public AnimationEndEvent(@NotNull Player player, @NotNull MenuView inventory,
                             @NotNull Animation animation, @NotNull AnimationPlayback playback, boolean completed) {
        this.player = player;
        this.inventory = inventory;
        this.animation = animation;
        this.playback = playback;
        this.completed = completed;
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
     * Returns the inventory the animation played on.
     *
     * @return the menu view
     */
    @Contract(pure = true)
    @NotNull
    public MenuView getInventory() {
        return this.inventory;
    }

    /**
     * Returns the animation that ended.
     *
     * @return the animation
     */
    @Contract(pure = true)
    @NotNull
    public Animation getAnimation() {
        return this.animation;
    }

    /**
     * Returns the playback that ended.
     *
     * @return the playback
     */
    @Contract(pure = true)
    @NotNull
    public AnimationPlayback getPlayback() {
        return this.playback;
    }

    /**
     * Returns whether every step was played in time, rather than the rest being applied at once.
     *
     * @return true if the animation reached its end on its own
     */
    @Contract(pure = true)
    public boolean isCompleted() {
        return this.completed;
    }
}
