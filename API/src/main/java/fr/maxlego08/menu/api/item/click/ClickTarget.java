package fr.maxlego08.menu.api.item.click;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * What a player clicks on with an item.
 *
 * @since 1.2.0.0
 */
public enum ClickTarget {

    /**
     * Nothing in reach. Minecraft also sends a right click on an entity that does nothing, such as a cow, as a click in
     * the air.
     */
    AIR,
    /**
     * A block.
     */
    BLOCK,
    /**
     * An entity: a mob, a player, an armor stand, an item frame.
     */
    ENTITY,
    /**
     * The air or a block, not an entity.
     */
    BOTH,
    /**
     * Everything.
     */
    ANY;

    /**
     * Tells whether a click on something is accepted.
     *
     * @param clicked what was clicked: {@link #AIR}, {@link #BLOCK} or {@link #ENTITY}
     * @return true when this target covers it
     */
    @Contract(pure = true)
    public boolean includes(@NotNull ClickTarget clicked) {
        return this == ANY || this == clicked || this == BOTH && (clicked == AIR || clicked == BLOCK);
    }
}
