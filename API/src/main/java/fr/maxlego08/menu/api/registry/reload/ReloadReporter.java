package fr.maxlego08.menu.api.registry.reload;

import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Collects what goes wrong while a snapshot is being built. An error rejects the whole snapshot,
 * a warning only gets reported.
 */
public interface ReloadReporter {

    /**
     * Reports an issue.
     *
     * @param severity how serious it is; an error rejects the snapshot
     * @param subject  the entry it is about, or {@code null}
     * @param message  what is wrong, meant for whoever wrote the file
     */
    void report(@NotNull ReloadReport.Severity severity, @Nullable Key subject, @NotNull String message);

    /**
     * Reports an error about no entry in particular; the snapshot is rejected.
     *
     * @param message what is wrong
     */
    default void error(@NotNull String message) {
        this.report(ReloadReport.Severity.ERROR, null, message);
    }

    /**
     * Reports an error about an entry; the snapshot is rejected.
     *
     * @param subject the entry it is about
     * @param message what is wrong
     */
    default void error(@NotNull Key subject, @NotNull String message) {
        this.report(ReloadReport.Severity.ERROR, subject, message);
    }

    /**
     * Reports a warning about no entry in particular.
     *
     * @param message what is wrong
     */
    default void warn(@NotNull String message) {
        this.report(ReloadReport.Severity.WARNING, null, message);
    }

    /**
     * Reports a warning about an entry.
     *
     * @param subject the entry it is about
     * @param message what is wrong
     */
    default void warn(@NotNull Key subject, @NotNull String message) {
        this.report(ReloadReport.Severity.WARNING, subject, message);
    }
}
