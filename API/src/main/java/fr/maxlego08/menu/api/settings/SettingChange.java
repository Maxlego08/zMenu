package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

/**
 * A setting whose value differs between two snapshots.
 *
 * @param setting  the setting
 * @param oldValue the value before
 * @param newValue the value after
 * @param <T>      the type of the value
 */
public record SettingChange<T>(@NotNull Setting<T> setting, @NotNull T oldValue, @NotNull T newValue) {
}
