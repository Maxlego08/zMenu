package fr.maxlego08.menu.api.dialog.handler;

import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.menu.open.OpenData;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Something a player did in a dialog: a click on its canvas, a change of a canvas value, an answer. Handlers and
 * events get it on the player's thread.
 *
 * @since 1.2.0.0
 */
public interface DialogInteraction {

    /**
     * Returns the player who interacted.
     *
     * @return the player
     */
    @NotNull
    Player player();

    /**
     * Returns the dialog the interaction happened in.
     *
     * @return the dialog
     */
    @NotNull
    DialogInventory dialog();

    /**
     * Returns the name of the dialog.
     *
     * @return the name of the dialog, {@code <plugin>:<name>}, as handlers are registered with
     */
    @NotNull
    String dialogName();

    /**
     * Returns the data of the opening.
     *
     * @return the data the dialog was opened with
     */
    @NotNull
    OpenData data();

    /**
     * Reads a value of the canvas state.
     *
     * @param key a key of the canvas state
     * @return its value for the player in this dialog, or null when it is not set
     */
    @Nullable
    String state(@NotNull String key);
}
