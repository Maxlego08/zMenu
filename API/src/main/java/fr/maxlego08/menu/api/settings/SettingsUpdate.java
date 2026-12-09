package fr.maxlego08.menu.api.settings;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Values of {@link Settings} that just changed, given to a {@link SettingsListener}.
 *
 * @param settings the settings
 * @param cause    why they changed
 * @param actor    who changed them, or null for the plugin itself and for a reload
 * @param before   the values before
 * @param after    the values now in use
 * @param changes  the changed settings, in the order of the schema, never empty
 */
public record SettingsUpdate(@NotNull Settings settings, @NotNull SettingsChangeCause cause, @Nullable CommandSender actor,
                             @NotNull SettingsSnapshot before, @NotNull SettingsSnapshot after, @NotNull List<SettingChange<?>> changes) {

    /**
     * Creates an update, copying the changes.
     *
     * @param settings the settings
     * @param cause    why they changed
     * @param actor    who changed them, or null
     * @param before   the values before
     * @param after    the values now in use
     * @param changes  the changed settings
     */
    public SettingsUpdate {
        changes = List.copyOf(changes);
    }

    /**
     * Returns whether a setting changed.
     *
     * @param setting a setting of the schema
     * @return whether it is one of the changes
     */
    public boolean changed(@NotNull Setting<?> setting) {
        return this.changes.stream().anyMatch(change -> change.setting() == setting);
    }
}
