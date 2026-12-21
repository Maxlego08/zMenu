package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.event.SettingsChangeEvent;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.Settings;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.logging.Logger;

/**
 * What {@link ZSettings} needs from the server: threads, events, permissions and a logger. Tests give their own.
 */
public interface SettingsRuntime {

    /**
     * @param task run on the global region thread
     */
    void sync(@NotNull Runnable task);

    /**
     * @param task run off the server threads
     */
    void async(@NotNull Runnable task);

    /**
     * @param event the event to fire
     * @return whether the change goes on (the event is not cancelled)
     */
    boolean fire(@NotNull SettingsChangeEvent event);

    /**
     * @param actor    who makes the change, or null for plugin code
     * @param settings the settings
     * @param setting  the setting changed
     * @return whether the actor may change it
     */
    boolean canEdit(@Nullable CommandSender actor, @NotNull Settings settings, @NotNull Setting<?> setting);

    @NotNull
    Logger logger();
}
