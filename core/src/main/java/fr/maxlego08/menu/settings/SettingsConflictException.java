package fr.maxlego08.menu.settings;

import org.jetbrains.annotations.NotNull;

/**
 * The file of the settings changed on disk, or cannot be read, so it must not be written.
 */
public final class SettingsConflictException extends Exception {

    public SettingsConflictException(@NotNull String message) {
        super(message);
    }
}
