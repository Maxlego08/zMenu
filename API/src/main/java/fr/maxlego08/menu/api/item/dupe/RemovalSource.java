package fr.maxlego08.menu.api.item.dupe;

import java.util.Locale;

/**
 * What a player did with a menu item outside its menu, when zMenu removed it. {@link #id()} is the
 * {@code %source%} of {@code anti-dupe-actions}.
 *
 * @since 1.2.0.0
 */
public enum RemovalSource {

    /**
     * Right or left click with it in hand.
     */
    INTERACT,
    /**
     * Right click on an entity with it in hand.
     */
    INTERACT_ENTITY,
    /**
     * Placed as a block.
     */
    PLACE,
    /**
     * Eaten or drunk.
     */
    CONSUME,
    /**
     * Dropped.
     */
    DROP,
    /**
     * Picked up from the ground.
     */
    PICKUP,
    /**
     * Swapped between the hands.
     */
    SWAP,
    /**
     * Clicked in an inventory (the slot, the cursor, a number key or the off-hand key).
     */
    CLICK;

    /**
     * Returns the lowercase id of this source.
     *
     * @return the name used in placeholders: {@code interact}, {@code interact_entity}, {@code place}...
     */
    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
