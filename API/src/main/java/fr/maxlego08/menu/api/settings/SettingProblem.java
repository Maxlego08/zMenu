package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Something wrong with the value of a setting found while reading a file.
 *
 * @param setting the setting, or null for a problem with the whole file (it cannot be read)
 * @param message what is wrong
 */
public record SettingProblem(@Nullable Setting<?> setting, @NotNull SettingMessage message) {

    @Override
    public String toString() {
        return this.setting == null ? this.message.format() : this.setting.path() + ": " + this.message.format();
    }
}
