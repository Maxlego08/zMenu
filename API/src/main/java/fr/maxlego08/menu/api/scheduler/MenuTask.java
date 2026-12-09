package fr.maxlego08.menu.api.scheduler;

/**
 * A task scheduled through the {@link MenuScheduler}.
 */
public interface MenuTask {

    /**
     * Stops the task; a task already running finishes its current run.
     */
    void cancel();

    /**
     * Returns whether the task was cancelled.
     *
     * @return true once the task was cancelled
     */
    boolean isCancelled();

}
