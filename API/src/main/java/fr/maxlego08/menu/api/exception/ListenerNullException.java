package fr.maxlego08.menu.api.exception;

import java.io.Serial;

/**
 * Thrown when a {@code null} listener is registered.
 */
public class ListenerNullException extends Error {

    /**
     * Serialization version.
     */
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with no message.
     */
    public ListenerNullException() {
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     */
    public ListenerNullException(String message) {
        super(message);
    }

    /**
     * Creates the exception.
     *
     * @param cause the cause, or {@code null}
     */
    public ListenerNullException(Throwable cause) {
        super(cause);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     * @param cause   the cause, or {@code null}
     */
    public ListenerNullException(String message, Throwable cause) {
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
    public ListenerNullException(String message, Throwable cause, boolean enableSuppression,
                                 boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

}
