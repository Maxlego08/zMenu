package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.settings.SettingMessage;
import org.jetbrains.annotations.NotNull;

/**
 * The file of the settings changed on disk, or cannot be read, so it must not be written.
 */
public final class SettingsConflictException extends Exception {

    private final transient SettingMessage message;

    public SettingsConflictException(@NotNull SettingMessage message) {
        super(message.format());
        this.message = message;
    }

    /**
     * @return why, translatable
     */
    @NotNull
    public SettingMessage message() {
        return this.message;
    }
}
