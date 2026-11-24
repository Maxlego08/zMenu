package fr.maxlego08.menu.common.hook;

/**
 * The points of zMenu's startup and shutdown at which {@link PluginHook}s are run, in the order they happen.
 */
public enum HookPhase {

    /**
     * {@code onLoad} of zMenu; the hooked plugins are only loaded, not enabled.
     */
    LOAD,
    /**
     * Early in {@code onEnable}, right after the configuration is loaded and before the storage and the managers.
     */
    ENABLE,
    /**
     * In {@code onEnable}, where the client version providers are registered, before zMenu's own Paper provider.
     */
    CLIENT_VERSION,
    /**
     * In {@code onEnable}, after the dialogs and before the listeners and the commands are registered.
     */
    LATE_ENABLE,
    /**
     * In {@code onEnable}, with the other plugin hooks, after the material loaders and before the menus are loaded.
     */
    REGISTER,
    /**
     * At the end of {@code onEnable}, once the menus and the data are loaded.
     */
    POST_ENABLE,
    /**
     * Early in {@code onDisable}.
     */
    DISABLE
}
