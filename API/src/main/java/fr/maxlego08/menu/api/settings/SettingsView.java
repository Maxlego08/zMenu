package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

/**
 * Values of the settings of a schema, read-only.
 */
@FunctionalInterface
public interface SettingsView {

    /**
     * Returns the value of a setting.
     *
     * @param setting a setting of the schema
     * @param <T>     the type of the value
     * @return its value
     * @throws IllegalArgumentException when the setting is not in the schema
     */
    @NotNull
    <T> T get(@NotNull Setting<T> setting);
}
