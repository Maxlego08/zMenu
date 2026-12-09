package fr.maxlego08.menu.api.exception;

/**
 * Thrown when a dialog or one of its parts (body, canvas, input) is invalid while it is loaded.
 */
public class DialogException extends RuntimeException {
    /**
     * Creates the exception.
     *
     * @param message what is wrong with the dialog, usually naming its file and path
     */
    public DialogException(String message) {
        super(message);
    }
}
