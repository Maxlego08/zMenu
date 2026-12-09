package fr.maxlego08.menu.api.menu.open;

/**
 * What came of a {@link MenuOpenRequest}.
 *
 * @since 1.2.0.0
 */
public enum OpenResult {

    /**
     * The menu is open.
     */
    OPENED,
    /**
     * The menu is built off the main thread and opens a little later.
     */
    OPENING,
    /**
     * The open requirement of the menu refused the player.
     */
    DENIED,
    /**
     * A listener of the open event cancelled it.
     */
    CANCELLED,
    /**
     * The menu could not be opened (error, nothing to go back to, unknown menu).
     */
    FAILED;

    /**
     * Tells whether the opening succeeded.
     *
     * @return true when the menu is or will be shown
     */
    public boolean isSuccess() {
        return this == OPENED || this == OPENING;
    }
}
