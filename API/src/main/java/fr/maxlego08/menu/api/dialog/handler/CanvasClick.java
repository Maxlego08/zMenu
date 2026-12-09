package fr.maxlego08.menu.api.dialog.handler;

import fr.maxlego08.menu.api.dialog.canvas.source.CanvasEntry;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * A click on an element of a canvas: a button, an item, the second click of a confirm. First
 * {@link fr.maxlego08.menu.api.event.CanvasClickEvent}, then the click handlers of the element, then its YAML
 * requirements and actions, then a redraw when the element has {@code refresh} or a handler asked for one.
 *
 * @since 1.2.0.0
 */
public interface CanvasClick extends DialogInteraction {

    /**
     * Returns the element clicked.
     *
     * @return the name of the element clicked; in a list, the name of the element of its template
     */
    @NotNull
    String element();

    /**
     * Returns the list the element is drawn in.
     *
     * @return the name of the list the element is drawn in, if any
     */
    @NotNull
    Optional<String> list();

    /**
     * Returns the entry the element is drawn for.
     *
     * @return the entry the element is drawn for, inside a list fed by a source
     */
    @NotNull
    Optional<CanvasEntry> entry();

    /**
     * Skips the YAML requirements and actions of the element. The handlers after this one still run.
     */
    void cancel();

    /**
     * Returns whether the click was cancelled.
     *
     * @return true when a handler cancelled the click
     */
    boolean isCancelled();

    /**
     * Draws the dialog again after the click, with the same opening: data, history and page are kept.
     */
    void refresh();
}
