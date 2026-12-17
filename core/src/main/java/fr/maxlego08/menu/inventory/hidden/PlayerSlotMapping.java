package fr.maxlego08.menu.inventory.hidden;

/**
 * Where a player inventory slot (0-8 hotbar, 9-35 storage, 36-39 armor, 40 offhand) sits in the slot list of a window,
 * as the client numbers it.
 *
 * <p>Window 0 is the player's own inventory: crafting result and grid (0-4), armor (5-8, helmet first), storage
 * (9-35), hotbar (36-44), offhand (45). Any other window lists its top inventory first, then the 27 storage slots and
 * the 9 hotbar slots, and has no armor or offhand slot.</p>
 */
public final class PlayerSlotMapping {

    /**
     * The id of the player's own inventory window.
     */
    public static final int PLAYER_WINDOW = 0;

    /**
     * The window id the server uses to set a slot of the player inventory whatever window is open.
     */
    public static final int PLAYER_INVENTORY = -2;

    /**
     * Number of storage and hotbar slots a window shows under its top inventory.
     */
    public static final int STORAGE_SIZE = 36;

    /**
     * The offhand slot of the player inventory.
     */
    public static final int OFFHAND_SLOT = 40;

    private PlayerSlotMapping() {
    }

    /**
     * @param windowId   the window, {@link #PLAYER_WINDOW} for the player's own inventory
     * @param topSize    the size of the top inventory of that window, ignored for {@link #PLAYER_WINDOW}
     * @param playerSlot the player inventory slot
     * @return the index of that slot in the window, or -1 when the window does not show it
     */
    public static int toWindowIndex(int windowId, int topSize, int playerSlot) {
        if (windowId == PLAYER_WINDOW) {
            if (playerSlot >= 0 && playerSlot <= 8) return STORAGE_SIZE + playerSlot;
            if (playerSlot >= 9 && playerSlot <= 35) return playerSlot;
            if (playerSlot >= 36 && playerSlot <= 39) return 8 - (playerSlot - 36);
            if (playerSlot == OFFHAND_SLOT) return 45;
            return -1;
        }
        if (playerSlot >= 0 && playerSlot <= 8) return topSize + 27 + playerSlot;
        if (playerSlot >= 9 && playerSlot <= 35) return topSize + playerSlot - 9;
        return -1;
    }

    /**
     * @param topSize the size of the top inventory of the window, 0 for the player's own inventory
     * @param index   an index in that window
     * @return the player inventory slot at that index, or -1 when the index is not a player inventory slot
     */
    public static int fromWindowIndex(int topSize, int index) {
        if (topSize == 0) {
            if (index >= 36 && index <= 44) return index - STORAGE_SIZE;
            if (index >= 9 && index <= 35) return index;
            if (index >= 5 && index <= 8) return 36 + (8 - index);
            if (index == 45) return OFFHAND_SLOT;
            return -1;
        }
        int offset = index - topSize;
        if (offset >= 0 && offset < 27) return offset + 9;
        if (offset >= 27 && offset < STORAGE_SIZE) return offset - 27;
        return -1;
    }
}
