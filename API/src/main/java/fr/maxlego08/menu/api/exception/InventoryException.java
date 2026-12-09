package fr.maxlego08.menu.api.exception;

import java.io.Serial;

/**
 * Thrown when an inventory file cannot be loaded; the parent of the more specific inventory loading exceptions.
 */
public class InventoryException extends Exception {

    /**
     * Serialization version.
     */
    @Serial
    private static final long serialVersionUID = 2498115281127927055L;

    /**
     * Creates the exception with no message.
     */
    public InventoryException() {
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     */
    public InventoryException(String message) {
        super(message);
    }

    /**
     * Creates the exception.
     *
     * @param cause the cause, or {@code null}
     */
    public InventoryException(Throwable cause) {
        super(cause);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     * @param cause   the cause, or {@code null}
     */
    public InventoryException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Creates the exception.
     *
     * @param message            the detail message
     * @param cause              the cause, or {@code null}
     * @param enableSuppression  whether suppression is enabled
     * @param writableStackTrace whether the stack trace is writable
     */
    public InventoryException(String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

}
