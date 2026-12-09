package fr.maxlego08.menu.api.exception;

/**
 * Thrown when a dialog (or Bedrock form) file to load does not exist.
 */
public class DialogFileNotFound extends RuntimeException {
    /**
     * Creates the exception.
     *
     * @param message the message, naming the missing file
     */
    public DialogFileNotFound(String message) {
        super(message);
    }
}
