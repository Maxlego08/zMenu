package fr.maxlego08.menu.api.exception;

import java.io.Serial;

/**
 * Thrown when a button of an inventory, pattern or dialog file cannot be loaded, for example when its type is unknown
 * or not valid where it is used.
 */
public class InventoryButtonException extends InventoryException {

    /**
     * Serialization version.
     */
    @Serial
    private static final long serialVersionUID = -8733148642557198564L;

    /**
     * Creates the exception with no message.
     */
    public InventoryButtonException() {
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
    public InventoryButtonException(String message, Throwable cause, boolean enableSuppression,
                                    boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     * @param cause   the cause, or {@code null}
     */
    public InventoryButtonException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     */
    public InventoryButtonException(String message) {
        super(message);
    }

    /**
     * Creates the exception.
     *
     * @param cause the cause, or {@code null}
     */
    public InventoryButtonException(Throwable cause) {
        super(cause);
    }

}
