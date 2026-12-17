package fr.maxlego08.menu.api.dialog.handler;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * A change of a value of the canvas state, made by a widget or a {@code canvas-*} action, before it is written. First
 * {@link fr.maxlego08.menu.api.event.CanvasStateChangeEvent}, then the change handlers of the key, then the
 * {@code on-change} actions. A refused change leaves the value as it was; a widget draws the dialog again.
 * <p>
 * {@link fr.maxlego08.menu.api.dialog.canvas.CanvasStateService#set} called by a plugin announces nothing.
 *
 * @since 1.2.0.0
 */
public interface CanvasChange extends DialogInteraction {

    /**
     * Returns the widget that makes the change.
     *
     * @return the widget that changes the value, or empty for a {@code canvas-*} action
     */
    @NotNull
    Optional<String> element();

    /**
     * Returns the key of the changed value.
     *
     * @return the key of the value
     */
    @NotNull
    String key();

    /**
     * Returns the value before the change.
     *
     * @return the value before the change, or null when it was not set
     */
    @Nullable
    String previous();

    /**
     * Returns the value after the change.
     *
     * @return the new value, or null when the value is removed
     */
    @Nullable
    String value();

    /**
     * Refuses the change: the value stays as it was. The handlers after this one still run.
     */
    void reject();

    /**
     * Returns whether the change was refused.
     *
     * @return true when a handler refused the change
     */
    boolean isRejected();
}
