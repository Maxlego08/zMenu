package fr.maxlego08.menu.api.settings;

/**
 * The outcome of {@link SettingsTransaction#commit}.
 */
public enum SettingsCommitStatus {

    /**
     * The changes are written in the file and applied.
     */
    APPLIED,

    /**
     * Nothing to apply: every value is the one already in use.
     */
    NO_CHANGES,

    /**
     * Some values are invalid; see {@link SettingsCommitResult#problems()}.
     */
    INVALID,

    /**
     * The actor may not change some of the settings; see {@link SettingsCommitResult#problems()}.
     */
    DENIED,

    /**
     * The settings or the file changed since the transaction started; start again from the current values.
     */
    CONFLICT,

    /**
     * A listener of {@link fr.maxlego08.menu.api.event.SettingsChangeEvent} cancelled the change.
     */
    CANCELLED,

    /**
     * The file could not be written; nothing was applied.
     */
    FAILED
}
