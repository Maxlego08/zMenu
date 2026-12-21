package fr.maxlego08.menu.api.storage;

import org.jetbrains.annotations.NotNull;

/**
 * A read of the {@link StorageManager} failed: the data is unknown, which is not the same as
 * missing. A caller granting something once must not take it for "never granted".
 */
public final class StorageReadException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message what was being read
     * @param cause   why the read failed
     */
    public StorageReadException(@NotNull String message, @NotNull Throwable cause) {
        super(message, cause);
    }
}
