/**
 *
 */
package fr.maxlego08.menu.api.exception;

/**
 * Represents an exception thrown when there is an error related to item enchanting.
 */
public class ItemEnchantException extends Exception {
    /**
     * Creates the exception with no message.
     */
    public ItemEnchantException() {
        super();
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     */
    public ItemEnchantException(String message) {
        super(message);
    }

    /**
     * Creates the exception.
     *
     * @param cause the cause, or {@code null}
     */
    public ItemEnchantException(Throwable cause) {
        super(cause);
    }

    /**
     * Creates the exception.
     *
     * @param message the detail message
     * @param cause   the cause, or {@code null}
     */
    public ItemEnchantException(String message, Throwable cause) {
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
    public ItemEnchantException(String message, Throwable cause, boolean enableSuppression,
                                boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

}
