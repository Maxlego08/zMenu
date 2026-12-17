package fr.maxlego08.menu.api.menu.view;

import org.jetbrains.annotations.NotNull;

/**
 * A slot of a view: in the menu, or in the player inventory under it. Slot 3 of the menu and slot 3 of the player
 * inventory are two different slots.
 *
 * @param playerInventory true for a slot of the player inventory (0 to 35), false for one of the menu
 * @param index           the slot in that inventory
 * @since 1.2.0.0
 */
public record SlotRef(boolean playerInventory, int index) {

    /**
     * Refers to a slot of the menu.
     *
     * @param index a slot of the menu
     * @return the slot
     */
    public static @NotNull SlotRef menu(int index) {
        return new SlotRef(false, index);
    }

    /**
     * Refers to a slot of the player inventory.
     *
     * @param index a slot of the player inventory, 0 to 35
     * @return the slot
     */
    public static @NotNull SlotRef player(int index) {
        return new SlotRef(true, index);
    }

    /**
     * Refers to a slot of the menu or of the player inventory.
     *
     * @param playerInventory true for the player inventory
     * @param index           the slot
     * @return the slot
     */
    public static @NotNull SlotRef of(boolean playerInventory, int index) {
        return new SlotRef(playerInventory, index);
    }
}
