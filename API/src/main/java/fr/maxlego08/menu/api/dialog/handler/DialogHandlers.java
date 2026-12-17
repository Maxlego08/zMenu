package fr.maxlego08.menu.api.dialog.handler;

import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * The handlers of one plugin: Java code run on clicks, changes and answers of dialogs, bound by the name of the dialog
 * and of its element, key or button. They serve the dialogs written in YAML as well as those built in code, and stay
 * through {@code /zm reload} and the server owner's edits that keep the names. They are removed when the plugin
 * disables.
 * <p>
 * A dialog name without a plugin is the plugin's own: {@code homes} is {@code <plugin>:homes}. A full
 * {@code <plugin>:<name>} reaches another plugin's dialog, {@code zmenu:shop} one of zMenu's. Names are read in any
 * case.
 *
 * <pre>{@code
 * DialogHandlers handlers = zMenu.getDialogManager().handlers(this);
 * handlers.onClick("homes", "go", click -> click.entry().ifPresent(home -> teleport(click.player(), home.id())));
 * handlers.onChange("homes", "sort", change -> { if (!allowed(change)) change.reject(); });
 * handlers.onResponse("homes", "close", response -> log(response.inputs()));
 * }</pre>
 * Handlers run on the player's thread, in the order they were registered; one that throws is logged and the others
 * still run.
 *
 * @since 1.2.0.0
 */
public interface DialogHandlers {

    /**
     * Runs code when an element of a canvas is clicked. An element with a click handler is clickable even without
     * YAML actions.
     *
     * @param dialog  the dialog
     * @param element the name of the element; in a list, the name of the element of its template
     * @param handler the code
     * @return these handlers
     */
    @NotNull
    DialogHandlers onClick(@NotNull String dialog, @NotNull String element, @NotNull Consumer<CanvasClick> handler);

    /**
     * Runs code before a value of the canvas state changes, by a widget or a {@code canvas-*} action.
     *
     * @param dialog the dialog
     * @param key    the key of the value; a widget's key is its name unless it sets {@code key}
     * @param handler the code
     * @return these handlers
     */
    @NotNull
    DialogHandlers onChange(@NotNull String dialog, @NotNull String key, @NotNull Consumer<CanvasChange> handler);

    /**
     * Runs code when a button of a dialog running zMenu actions is clicked.
     *
     * @param dialog the dialog
     * @param button the name of the button, see {@link DialogResponse#button()}
     * @param handler the code
     * @return these handlers
     */
    @NotNull
    DialogHandlers onResponse(@NotNull String dialog, @NotNull String button, @NotNull Consumer<DialogResponse> handler);

    /**
     * Removes every handler of the plugin.
     */
    void clear();
}
