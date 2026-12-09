package fr.maxlego08.menu.api.settings;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The live settings of a {@link SettingsSchema} registered by a plugin with {@link SettingsService#register}: the
 * current values, how to change them and how to be told when they change.
 * <p>
 * Reads are lock-free: {@link #get} reads the current {@link SettingsSnapshot}, which a commit or a reload replaces at
 * once. Keep the {@code Settings} (or read it again from the service) rather than a snapshot, to see the changes.
 */
public interface Settings extends Keyed, SettingsView {

    /**
     * Returns the key of the settings.
     *
     * @return {@code <plugin>:<schema id>}, both lower case, such as {@code zmenu:zmenu}
     */
    @Override
    @NotNull Key key();

    /**
     * Returns the owner.
     *
     * @return the plugin that registered the settings
     */
    @NotNull
    Plugin plugin();

    /**
     * Returns the schema.
     *
     * @return the declaration of the settings
     */
    @NotNull
    SettingsSchema schema();

    /**
     * Returns the current values.
     *
     * @return the current values
     */
    @NotNull
    SettingsSnapshot snapshot();

    @Override
    default <T> @NotNull T get(@NotNull Setting<T> setting) {
        return this.snapshot().get(setting);
    }

    /**
     * Returns the problems of the last read.
     *
     * @return what was wrong in the file when it was last read
     */
    @NotNull
    List<SettingProblem> problems();

    /**
     * Starts a change of several settings, applied together by {@link SettingsTransaction#commit}.
     *
     * @return a transaction based on the current values
     */
    @NotNull
    SettingsTransaction edit();

    /**
     * Reads the file again, replaces the values and tells the listeners what changed
     * ({@link SettingsChangeCause#RELOAD}). Problems are logged and kept in {@link #problems()}.
     *
     * @return the values and problems read
     */
    @NotNull
    SettingsLoad reload();

    /**
     * Listens to the changes of one setting.
     *
     * @param setting  a setting of the schema
     * @param listener told on the global region thread after the setting changed, by a commit or a reload
     * @param <T>      the type of the value
     * @return removes the listener
     */
    @NotNull
    <T> Runnable listen(@NotNull Setting<T> setting, @NotNull SettingListener<? super T> listener);

    /**
     * Listens to every change of the settings.
     *
     * @param listener told on the global region thread after any commit or reload that changed at least one setting
     * @return removes the listener
     */
    @NotNull
    Runnable listen(@NotNull SettingsListener listener);
}
