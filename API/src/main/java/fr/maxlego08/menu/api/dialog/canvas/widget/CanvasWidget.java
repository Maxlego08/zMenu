package fr.maxlego08.menu.api.dialog.canvas.widget;

import fr.maxlego08.menu.api.dialog.canvas.CanvasElement;
import fr.maxlego08.menu.api.dialog.canvas.CanvasRenderContext;
import fr.maxlego08.menu.api.dialog.canvas.CanvasStateService;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A canvas element that keeps a value in the canvas state ({@code %canvas_<key>%}) and changes it on a click.
 * Build one on {@link AbstractCanvasWidget}, which gives the state, the click path, {@code enabled},
 * {@code hover}, {@code on-change} and the change event like the built-in widgets.
 */
public interface CanvasWidget extends CanvasElement {

    /**
     * Returns the state key.
     *
     * @return The state key of its value.
     */
    @NotNull
    String key();

    /**
     * Returns the lifetime of a change.
     *
     * @return How long a change is kept.
     */
    @NotNull
    CanvasStateService.Keep keep();

    /**
     * Returns the value for a player.
     *
     * @param context The player.
     * @return The current value: the stored one, else the default with its placeholders resolved.
     */
    @NotNull
    String value(@NotNull CanvasRenderContext context);

    /**
     * The mistakes of this widget in a canvas, listed by {@code /zmenu dialogs canvas} once the dialogs load.
     *
     * @param canvasWidth  The width of the canvas.
     * @param canvasHeight The height of the canvas.
     * @return The problems, empty when there are none.
     */
    default @NotNull List<String> problems(int canvasWidth, int canvasHeight) {
        return List.of();
    }

    /**
     * Returns the child elements; none by default.
     *
     * @return The elements this widget holds (pages, window elements), checked like the elements of the canvas.
     */
    default @NotNull List<CanvasElement> children() {
        return List.of();
    }
}
