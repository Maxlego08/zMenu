package fr.maxlego08.menu.api.menu.saved;

/**
 * Why a player's inventory is given back, see {@link ClearedInventoryService#leave}.
 *
 * @since 1.2.0.0
 */
public enum LeaveReason {

    /**
     * The menu was closed and no other zMenu menu replaced it.
     */
    CLOSED,
    /**
     * A menu that does not clear the inventory, or clears it another way, replaced it.
     */
    SWITCH,
    /**
     * The menu could not be shown.
     */
    OPEN_FAILED,
    /**
     * The player left the server.
     */
    QUIT,
    /**
     * The player died.
     */
    DEATH,
    /**
     * zMenu is disabling.
     */
    SHUTDOWN,
    /**
     * The player joined with an inventory still emptied, after a crash. When every stored item is still in its slot
     * (another plugin brought back the inventory from before the menu without the player data), the copy is not given
     * a second time but kept aside in the player data.
     */
    RECOVERY
}
