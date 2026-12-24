package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.menu.Menu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * An item that does something when a player clicks with it: it opens a menu ({@code open-with-item}) or runs actions
 * (the {@code on-click} mechanic of a custom item). Used by {@link ItemClickListener}.
 */
public interface ItemUse {

    /**
     * @return the menu it opens, or null when it runs actions
     */
    @Nullable Menu menu();

    /**
     * @return the id of the custom item, or null when it is not one
     */
    @Nullable String itemId();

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

    /**
     * Called instead of {@link #use} when the cooldown is not over.
     *
     * @param click     the click
     * @param remaining the time left, in milliseconds
     */
    default void onCooldown(@NotNull ItemClick click, long remaining) {
    }

    /**
     * @return whether the player sees the cooldown on the item
     */
    default boolean showsCooldown() {
        return false;
    }

    /**
     * Shows the cooldown that just started on the item. Only called when {@link #showsCooldown()}.
     *
     * @param click the click that used the item
     */
    default void showCooldown(@NotNull ItemClick click) {
    }
}
