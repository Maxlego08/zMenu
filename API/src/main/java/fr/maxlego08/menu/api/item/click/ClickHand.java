package fr.maxlego08.menu.api.item.click;

import org.bukkit.inventory.EquipmentSlot;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * The hand a player clicks with.
 *
 * @since 1.2.0.0
 */
public enum ClickHand {

    /**
     * The main hand.
     */
    MAIN,
    /**
     * The off hand. It only does right clicks.
     */
    OFF,
    /**
     * Both hands.
     */
    ANY;

    /**
     * Tells whether a click with a hand is accepted.
     *
     * @param hand {@link EquipmentSlot#HAND} or {@link EquipmentSlot#OFF_HAND}
     * @return true when this covers the hand
     */
    @Contract(pure = true)
    public boolean includes(@NotNull EquipmentSlot hand) {
        return this == ANY || this == (hand == EquipmentSlot.OFF_HAND ? OFF : MAIN);
    }
}
