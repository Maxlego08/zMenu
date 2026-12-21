package fr.maxlego08.menu.api.settings;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Pending changes to {@link Settings}, made on a copy of the values and applied together by {@link #commit}. Not
 * thread-safe: one transaction is used by one editor.
 */
public interface SettingsTransaction {

    /**
     * Returns the settings being changed.
     *
     * @return the settings being changed
     */
    @NotNull
    Settings settings();

    /**
     * Returns the values the transaction started from.
     *
     * @return the values when the transaction started; a commit fails with {@link SettingsCommitStatus#CONFLICT} if the
     * settings changed since
     */
    @NotNull
    SettingsSnapshot base();

    /**
     * Returns the values with the pending changes.
     *
     * @return the values with the pending changes
     */
    @NotNull
    SettingsSnapshot pending();

    /**
     * Sets a value. It is checked by {@link #validate()} and by {@link #commit}, not here, so an editor can keep an
     * invalid value to show it again with its problems.
     *
     * @param setting a setting of the schema
     * @param value   its new value
     * @param <T>     the type of the value
     * @return this transaction
     */
    @NotNull
    <T> SettingsTransaction set(@NotNull Setting<T> setting, @NotNull T value);

    /**
     * Sets a value from text (see {@link Setting#parse}), only when the text is a valid value.
     *
     * @param setting a setting of the schema
     * @param text    the text typed
     * @param <T>     the type of the value
     * @return the value read, or the problems; the transaction is unchanged when there are problems
     */
    @NotNull
    <T> SettingResult<T> setText(@NotNull Setting<T> setting, @NotNull String text);

    /**
     * Puts a setting back to its value in {@link #base()}.
     *
     * @param setting a setting of the schema
     * @return this transaction
     */
    @NotNull
    SettingsTransaction revert(@NotNull Setting<?> setting);

    /**
     * Sets a setting to its default value.
     *
     * @param setting a setting of the schema
     * @return this transaction
     */
    @NotNull
    SettingsTransaction reset(@NotNull Setting<?> setting);

    /**
     * Returns the pending changes.
     *
     * @return the pending changes, in the order of the schema
     */
    @NotNull
    List<SettingChange<?>> changes();

    /**
     * Validates the changed values.
     *
     * @return the problems of the changed values, by setting; empty when every change is valid
     */
    @NotNull
    Map<Setting<?>, List<SettingMessage>> validate();

    /**
     * Applies the changes: checks them, checks that {@code actor} may make them, fires
     * {@link fr.maxlego08.menu.api.event.SettingsChangeEvent}, writes the changed settings into the file (other keys and
     * comments are kept), then replaces the values and tells the listeners. Nothing is applied unless the status is
     * {@link SettingsCommitStatus#APPLIED}.
     *
     * @param actor who makes the change, checked against the permissions, or null for the plugin itself
     * @return the outcome, completed once the file is written
     */
    @NotNull
    CompletableFuture<SettingsCommitResult> commit(@Nullable CommandSender actor);
}
