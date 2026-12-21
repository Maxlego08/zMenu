package fr.maxlego08.menu.api.config.load;

import org.jetbrains.annotations.NotNull;

/**
 * Collects what goes wrong while a file loads, with the file and the path of the section it comes from, instead of each
 * loader logging or throwing on its own.
 */
public interface LoadReporter {

    /**
     * Something that loads anyway, differently from what was written.
     *
     * @param message what happened
     */
    void warn(@NotNull String message);

    /**
     * Something that does not load: the part it belongs to is skipped.
     *
     * @param message what happened
     */
    void error(@NotNull String message);

    /**
     * Returns whether loading this part failed somewhere.
     *
     * @return whether an error was reported through this reporter or one of its children
     */
    boolean hasErrors();
}
