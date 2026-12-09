package fr.maxlego08.menu.api.settings;

/**
 * When a new value of a {@link Setting} takes effect.
 */
public enum ApplyMode {

    /**
     * At once: the plugin reads the value each time it needs it, or a change listener applies it.
     */
    LIVE,

    /**
     * After the plugin reloads (for zMenu, {@code /zm reload}).
     */
    RELOAD,

    /**
     * After the server restarts.
     */
    RESTART
}
