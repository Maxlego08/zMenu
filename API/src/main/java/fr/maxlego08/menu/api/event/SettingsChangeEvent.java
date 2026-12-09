package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.settings.SettingChange;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsSnapshot;
import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Called on the global region thread before a {@link fr.maxlego08.menu.api.settings.SettingsTransaction} is applied,
 * once its values are valid and its actor allowed. Cancelling it applies nothing; the commit ends with
 * {@link fr.maxlego08.menu.api.settings.SettingsCommitStatus#CANCELLED}.
 * <p>
 * Not called for {@link Settings#reload()}: listen to the settings for every change.
 *
 * @since 1.2.0.0
 */
public class SettingsChangeEvent extends CancelledMenuEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Settings settings;
    private final CommandSender actor;
    private final SettingsSnapshot before;
    private final SettingsSnapshot after;
    private final List<SettingChange<?>> changes;
    private String cancelMessage;

    /**
     * Creates the event.
     *
     * @param settings the settings being changed
     * @param actor    who makes the change, or {@code null} for plugin code
     * @param before   the values in use
     * @param after    the values once applied
     * @param changes  the changes, in the order of the schema; copied
     */
    public SettingsChangeEvent(@NotNull Settings settings, @Nullable CommandSender actor, @NotNull SettingsSnapshot before,
                               @NotNull SettingsSnapshot after, @NotNull List<SettingChange<?>> changes) {
        this.settings = settings;
        this.actor = actor;
        this.before = before;
        this.after = after;
        this.changes = List.copyOf(changes);
    }

    /**
     * Returns the handler list of this event, as required by Bukkit.
     *
     * @return the handler list
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * Returns the settings being changed.
     *
     * @return the settings
     */
    @Contract(pure = true)
    public @NotNull Settings getSettings() {
        return this.settings;
    }

    /**
     * Returns who makes the change.
     *
     * @return who makes the change, or null for plugin code
     */
    @Contract(pure = true)
    public @Nullable CommandSender getActor() {
        return this.actor;
    }

    /**
     * Returns the values before the change.
     *
     * @return the values in use
     */
    @Contract(pure = true)
    public @NotNull SettingsSnapshot getBefore() {
        return this.before;
    }

    /**
     * Returns the values after the change.
     *
     * @return the values once applied
     */
    @Contract(pure = true)
    public @NotNull SettingsSnapshot getAfter() {
        return this.after;
    }

    /**
     * Returns the individual changes.
     *
     * @return the changes, in the order of the schema
     */
    @Contract(pure = true)
    public @NotNull List<SettingChange<?>> getChanges() {
        return this.changes;
    }

    /**
     * Returns the message given to the actor on cancellation.
     *
     * @return the reason given to the actor when the event is cancelled, or null for a generic one
     */
    @Contract(pure = true)
    public @Nullable String getCancelMessage() {
        return this.cancelMessage;
    }

    /**
     * Cancels the change with a reason for the actor.
     *
     * @param message the reason
     */
    public void cancel(@NotNull String message) {
        this.cancelMessage = message;
        this.setCancelled(true);
    }
}
