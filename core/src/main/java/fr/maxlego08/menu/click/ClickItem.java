package fr.maxlego08.menu.click;

import org.jetbrains.annotations.NotNull;

/**
 * An item that does something when a player clicks with it: it opens a menu ({@code open-with-item}) or runs actions
 * (the {@code on-click} mechanic of a custom item). Used by {@link ItemClickListener}.
 */
public interface ClickItem {

    /**
     * @return the name its cooldown is kept under, by player
     */
    @NotNull String cooldownId();

    /**
     * @return the time between two uses, in milliseconds, 0 for none
     */
    long cooldownMillis();

    /**
     * @return true when the click must do nothing else, such as placing the item or opening the block clicked
     */
    boolean cancelsClick();

    /**
     * Uses the item.
     *
     * @param click the click
     * @return true when it was used, false when the player was refused: the cooldown does not start then
     */
    boolean use(@NotNull ItemClick click);
}
