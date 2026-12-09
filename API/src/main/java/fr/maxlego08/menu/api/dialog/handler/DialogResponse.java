package fr.maxlego08.menu.api.dialog.handler;

import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * An answer to a dialog: a click on one of its buttons running zMenu actions ({@code custom-click}), with the values
 * of its inputs. First {@link fr.maxlego08.menu.api.event.DialogResponseEvent}, then the response handlers of the
 * button, then its actions. The dialog's {@code after-action} applies whatever they do.
 *
 * @since 1.2.0.0
 */
public interface DialogResponse extends DialogInteraction {

    /**
     * Returns the button clicked.
     *
     * @return the name of the button: its key under {@code multi-actions}, {@code yes} or {@code no} for a
     * confirmation, {@code notice}, {@code exit-button}, {@code server-links}
     */
    @NotNull
    String button();

    /**
     * Returns the values of the inputs.
     *
     * @return the values of the inputs, by key, as the player sent them
     */
    @NotNull
    Map<String, String> inputs();

    /**
     * Skips the actions of the button. The handlers after this one still run.
     */
    void cancel();

    /**
     * Returns whether the answer was cancelled.
     *
     * @return true when a handler cancelled the answer
     */
    boolean isCancelled();
}
