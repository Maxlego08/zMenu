package fr.maxlego08.menu.api.exception;

import java.io.Serial;

/**
 * Thrown when an item flag of an item configuration is not valid.
 */
public class ItemFlagException extends Exception {

    /**
     * Serialization version.
     */
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with no message.
     */
    public ItemFlagException() {
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     */
    public ItemFlagException(String message) {
        super(message);
    }

    /**
     * Creates the exception.
     *
     * @param cause the cause, or {@code null}
     */
    public ItemFlagException(Throwable cause) {
        super(cause);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     * @param cause   the cause, or {@code null}
     */
    public ItemFlagException(String message, Throwable cause) {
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
    public ItemFlagException(String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

}
