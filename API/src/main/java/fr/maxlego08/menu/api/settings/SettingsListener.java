package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

/**
 * Told when some values of {@link Settings} changed. See {@link Settings#listen(SettingsListener)}.
 */
@FunctionalInterface
public interface SettingsListener {

    /**
     * Called after some values changed.
     *
     * @param update what changed
     */
    void onUpdate(@NotNull SettingsUpdate update);
}
