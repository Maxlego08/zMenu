package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

/**
 * Told when the value of one {@link Setting} changed. See {@link Settings#listen(Setting, SettingListener)}.
 *
 * @param <T> the type of the value
 */
@FunctionalInterface
public interface SettingListener<T> {

    /**
     * Called after the value changed.
     *
     * @param oldValue the value before
     * @param newValue the value now in use
     */
    void onChange(@NotNull T oldValue, @NotNull T newValue);
}
