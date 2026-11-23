package fr.maxlego08.menu.common.hook;

import org.jetbrains.annotations.NotNull;

/**
 * An integration with another plugin, found by its {@link fr.maxlego08.menu.api.annotations.AutoHook} annotation
 * (with {@link fr.maxlego08.menu.api.annotations.RequiresPlugin} for the plugin it needs) and run by zMenu at each
 * {@link HookPhase}.
 * A phase is only run when {@link #isAvailable(HookPhase)} is true; a failing phase is logged and the hook skipped
 * for that phase.
 */
public interface PluginHook {

    /**
     * @return the name shown in the failed hooks log
     */
    @NotNull String getName();

    /**
     * @return the order of the hook within a phase, lower runs first
     */
    default int getPriority() {
        return 0;
    }

    /**
     * @param phase the phase about to run
     * @return true when the hook must run in this phase
     */
    default boolean isAvailable(@NotNull HookPhase phase) {
        return true;
    }

    default void onLoad(@NotNull HookContext context) {
    }

    default void onEnable(@NotNull HookContext context) {
    }

    default void onClientVersion(@NotNull HookContext context) {
    }

    default void onLateEnable(@NotNull HookContext context) {
    }

    default void onRegister(@NotNull HookContext context) {
    }

    default void onPostEnable(@NotNull HookContext context) {
    }

    default void onDisable(@NotNull HookContext context) {
    }

    /**
     * Runs the method of the given phase.
     *
     * @param phase   the phase
     * @param context the context
     */
    default void run(@NotNull HookPhase phase, @NotNull HookContext context) {
        switch (phase) {
            case LOAD -> this.onLoad(context);
            case ENABLE -> this.onEnable(context);
            case CLIENT_VERSION -> this.onClientVersion(context);
            case LATE_ENABLE -> this.onLateEnable(context);
            case REGISTER -> this.onRegister(context);
            case POST_ENABLE -> this.onPostEnable(context);
            case DISABLE -> this.onDisable(context);
        }
    }
}
