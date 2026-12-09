package fr.maxlego08.menu.api.menu.view;

/**
 * Why a {@link MenuView} closed.
 *
 * @since 1.2.0.0
 */
public enum CloseReason {

    /**
     * The window was closed: by the player, a close action, another plugin, or an inventory that is not a zMenu one.
     */
    CLOSED,
    /**
     * Another zMenu menu replaced it (another menu, another page, a refresh).
     */
    SWITCH,
    /**
     * The player died with the menu open.
     */
    DEATH,
    /**
     * The player left the server with the menu open.
     */
    QUIT,
    /**
     * The view was never shown: another plugin cancelled the opening, or building it failed. The player keeps what
     * they had before, the previous menu included; the close actions do not run.
     */
    OPEN_FAILED;

    /**
     * Tells whether the player leaves the menus, rather than switching to another one.
     *
     * @return true when the player leaves the menus: their history is dropped and their inventory given back
     */
    public boolean leavesTheMenus() {
        return this != SWITCH && this != OPEN_FAILED;
    }
}
