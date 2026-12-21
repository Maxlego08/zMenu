package fr.maxlego08.menu.api.exception;

import java.io.Serial;

/**
 * Thrown when an inventory cannot be opened for a player.
 */
public class InventoryOpenException extends Exception {


    /**
     * Serialization version.
     */
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with no message.
     */
    public InventoryOpenException() {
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
    public InventoryOpenException(String message, Throwable cause, boolean enableSuppression,
                                  boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     * @param cause   the cause, or {@code null}
     */
    public InventoryOpenException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     */
    public InventoryOpenException(String message) {
        super(message);
    }

    /**
     * Creates the exception.
     *
     * @param cause the cause, or {@code null}
     */
    public InventoryOpenException(Throwable cause) {
        super(cause);
    }

}
