package fr.maxlego08.menu.api.exception;

import java.io.Serial;

/**
 * Thrown when an inventory is registered under a name that is already taken.
 */
public class InventoryAlreadyExistException extends Error {

    /**
     * Serialization version.
     */
    @Serial
    private static final long serialVersionUID = -5611455794293458580L;

    /**
     * Creates the exception with no message.
     */
    public InventoryAlreadyExistException() {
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
    public InventoryAlreadyExistException(String message, Throwable cause, boolean enableSuppression,
                                          boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     * @param cause   the cause, or {@code null}
     */
    public InventoryAlreadyExistException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     */
    public InventoryAlreadyExistException(String message) {
        super(message);
    }

    /**
     * Creates the exception.
     *
     * @param cause the cause, or {@code null}
     */
    public InventoryAlreadyExistException(Throwable cause) {
        super(cause);
    }

}
