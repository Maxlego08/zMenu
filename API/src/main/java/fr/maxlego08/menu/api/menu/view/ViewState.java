package fr.maxlego08.menu.api.menu.view;

/**
 * Where a {@link MenuView} is in its life.
 *
 * @since 1.2.0.0
 */
public enum ViewState {

    /**
     * Created, its buttons are being built; the window is not shown yet.
     */
    OPENING,
    /**
     * Shown to the player.
     */
    OPEN,
    /**
     * Closed: its tasks are stopped and its close actions ran. A closed view never opens again.
     */
    CLOSED
}
