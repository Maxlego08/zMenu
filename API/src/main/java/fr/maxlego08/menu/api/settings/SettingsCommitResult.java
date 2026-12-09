package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The outcome of {@link SettingsTransaction#commit}.
 *
 * @param status   what happened
 * @param changes  the changes asked for, applied only when the status is {@link SettingsCommitStatus#APPLIED}
 * @param problems why, by setting, for {@link SettingsCommitStatus#INVALID} and {@link SettingsCommitStatus#DENIED}
 * @param message  why, for the actor, when the status is not {@code APPLIED} or {@code NO_CHANGES}, else null
 */
public record SettingsCommitResult(@NotNull SettingsCommitStatus status, @NotNull List<SettingChange<?>> changes,
                                   @NotNull Map<Setting<?>, List<SettingMessage>> problems, @Nullable SettingMessage message) {

    /**
     * Creates a result, copying the changes and problems.
     *
     * @param status   what happened
     * @param changes  the changes asked for
     * @param problems why, by setting
     * @param message  why, for the actor, or null
     */
    public SettingsCommitResult {
        changes = List.copyOf(changes);
        problems = Collections.unmodifiableMap(new LinkedHashMap<>(problems));
    }

    /**
     * Returns whether the commit was applied.
     *
     * @return whether the changes are applied
     */
    public boolean isApplied() {
        return this.status == SettingsCommitStatus.APPLIED;
    }

    /**
     * Returns the applied changes not yet in effect.
     *
     * @return the applied changes whose setting needs a reload or a restart to take effect
     */
    @NotNull
    public List<SettingChange<?>> pendingEffect() {
        if (!this.isApplied()) {
            return List.of();
        }
        return this.changes.stream().filter(change -> change.setting().applyMode() != ApplyMode.LIVE).toList();
    }
}
