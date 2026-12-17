package fr.maxlego08.menu.api.dialog.canvas;

import org.jetbrains.annotations.NotNull;

/**
 * A condition of a canvas, such as the {@code visible} key of an element or the {@code enabled} key of a widget,
 * read with {@link CanvasManager#condition(String)}.
 */
public interface CanvasCondition {

    /**
     * Returns the condition as written.
     *
     * @return The condition as written.
     */
    @NotNull
    String raw();

    /**
     * Tests the condition for the player of a drawing.
     *
     * @param context The player.
     * @return True if the condition holds for the player.
     */
    boolean test(@NotNull CanvasRenderContext context);
}
