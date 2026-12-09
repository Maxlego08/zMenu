package fr.maxlego08.menu.api.settings;

/**
 * Why the values of {@link Settings} changed.
 */
public enum SettingsChangeCause {

    /**
     * A {@link SettingsTransaction} was committed (settings editor, command, plugin code).
     */
    EDIT,

    /**
     * The file was read again ({@link Settings#reload()}).
     */
    RELOAD
}
