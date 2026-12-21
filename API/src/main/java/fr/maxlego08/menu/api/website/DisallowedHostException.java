package fr.maxlego08.menu.api.website;

import java.io.IOException;

/**
 * Thrown when a file is downloaded from a host that is not allowed.
 */
public class DisallowedHostException extends IOException {
    /**
     * Creates the exception.
     *
     * @param message the detail message
     */
    public DisallowedHostException(String message) {
        super(message);
    }
}