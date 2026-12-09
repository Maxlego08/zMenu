package fr.maxlego08.menu.api.menu.view;

import org.jetbrains.annotations.NotNull;

/**
 * The view of an anvil menu, where the player types a text in the rename field.
 */
public interface AnvilMenuView extends MenuView {
    /**
     * Returns the text the player typed.
     *
     * @return the text of the rename field, empty when nothing is typed
     */
    @NotNull String getCurrentText();
}
