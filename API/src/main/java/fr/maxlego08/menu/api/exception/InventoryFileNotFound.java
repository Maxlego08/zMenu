package fr.maxlego08.menu.api.exception;

import java.io.Serial;

/**
 * Thrown when the inventory file to load does not exist.
 */
public class InventoryFileNotFound extends InventoryException {

    /**
     * Serialization version.
     */
    @Serial
    private static final long serialVersionUID = 5794114572465101305L;

    /**
     * Creates the exception with no message.
     */
    public InventoryFileNotFound() {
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
    public InventoryFileNotFound(String message, Throwable cause, boolean enableSuppression,
                                 boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     * @param cause   the cause, or {@code null}
     */
    public InventoryFileNotFound(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     */
    public InventoryFileNotFound(String message) {
        super(message);
    }

    /**
     * Creates the exception.
     *
     * @param cause the cause, or {@code null}
     */
    public InventoryFileNotFound(Throwable cause) {
        super(cause);
    }

}
