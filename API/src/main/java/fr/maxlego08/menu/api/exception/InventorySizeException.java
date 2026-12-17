package fr.maxlego08.menu.api.exception;

import java.io.Serial;

/**
 * Thrown when the size of an inventory or pattern file is not valid (a chest inventory needs a multiple of 9 from 9 to 54).
 */
public class InventorySizeException extends InventoryException {

    /**
     * Serialization version.
     */
    @Serial
    private static final long serialVersionUID = 8685275095501686794L;

    /**
     * Creates the exception with no message.
     */
    public InventorySizeException() {
        super();
    }

    /**
     * Creates the exception.
     *
     * @param message            the detail message
     * @param cause              the cause, or {@code null}
     * @param enableSuppression  whether suppression is enabled
     * @param writableStackTrace whether the stack trace is writable
     */
    public InventorySizeException(String message, Throwable cause, boolean enableSuppression,
                                  boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     * @param cause   the cause, or {@code null}
     */
    public InventorySizeException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     */
    public InventorySizeException(String message) {
        super(message);
    }

    /**
     * Creates the exception.
     *
     * @param cause the cause, or {@code null}
     */
    public InventorySizeException(Throwable cause) {
        super(cause);
    }

}
