package fr.maxlego08.menu.api.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Schedules zMenu's tasks on Paper's schedulers, so they run on the right thread on Paper and on Folia: the global
 * region for server-wide work, the entity's scheduler for a player, the region's for a location, or asynchronously.
 *
 * <p>Delays and periods without a {@link TimeUnit} are in ticks.</p>
 */
public interface MenuScheduler {

    /**
     * Returns whether the server runs Folia.
     *
     * @return true when the server is Folia
     */
    boolean isFolia();

    /**
     * Runs a task on the global region, on the next tick.
     *
     * @param task the task, given its own handle
     */
    void run(@NotNull Consumer<MenuTask> task);

    /**
     * Runs a task on the global region, on the next tick.
     *
     * @param task the task, given its own handle
     */
    void runNextTick(@NotNull Consumer<MenuTask> task);

    /**
     * Runs a task on the global region after a delay.
     *
     * @param task  the task
     * @param delay the delay in ticks; values below 1 count as 1
     * @return the scheduled task
     */
    MenuTask runLater(@NotNull Runnable task, long delay);

    /**
     * Runs a task on the global region after a delay.
     *
     * @param task  the task, given its own handle
     * @param delay the delay in ticks; values below 1 count as 1
     * @return the scheduled task
     */
    MenuTask runLater(@NotNull Consumer<MenuTask> task, long delay);

    /**
     * Runs a task on the global region after a delay, rounded down to whole ticks (at least one).
     *
     * @param task  the task
     * @param delay the delay
     * @param unit  the unit of the delay
     * @return the scheduled task
     */
    MenuTask runLater(@NotNull Runnable task, long delay, @NotNull TimeUnit unit);

    /**
     * Runs a task repeatedly on the global region.
     *
     * @param task   the task
     * @param delay  the delay before the first run, in ticks; values below 1 count as 1
     * @param period the time between runs, in ticks; values below 1 count as 1
     * @return the scheduled task
     */
    MenuTask runTimer(@NotNull Runnable task, long delay, long period);

    /**
     * Runs a task repeatedly on the global region; times are rounded down to whole ticks (at least one).
     *
     * @param task   the task
     * @param delay  the delay before the first run
     * @param period the time between runs
     * @param unit   the unit of the delay and period
     * @return the scheduled task
     */
    MenuTask runTimer(@NotNull Runnable task, long delay, long period, @NotNull TimeUnit unit);

    /**
     * Runs a task off the server threads, now.
     *
     * @param task the task, given its own handle
     */
    void runAsync(@NotNull Consumer<MenuTask> task);

    /**
     * Runs a task off the server threads after a delay.
     *
     * @param task  the task
     * @param delay the delay in ticks (50 ms each)
     * @return the scheduled task
     */
    MenuTask runLaterAsync(@NotNull Runnable task, long delay);

    /**
     * Runs a task off the server threads after a delay.
     *
     * @param task  the task
     * @param delay the delay; values below 1 count as 1
     * @param unit  the unit of the delay
     * @return the scheduled task
     */
    MenuTask runLaterAsync(@NotNull Runnable task, long delay, @NotNull TimeUnit unit);

    /**
     * Runs a task repeatedly off the server threads.
     *
     * @param task   the task
     * @param delay  the delay before the first run, in ticks (50 ms each)
     * @param period the time between runs, in ticks (50 ms each)
     * @return the scheduled task
     */
    MenuTask runTimerAsync(@NotNull Runnable task, long delay, long period);

    /**
     * Runs a task repeatedly off the server threads.
     *
     * @param task   the task
     * @param delay  the delay before the first run; values below 1 count as 1
     * @param period the time between runs; values below 1 count as 1
     * @param unit   the unit of the delay and period
     * @return the scheduled task
     */
    MenuTask runTimerAsync(@NotNull Runnable task, long delay, long period, @NotNull TimeUnit unit);

    /**
     * Runs a task on the thread that owns the entity, on the next tick. If the entity is removed first (a player who
     * logged out), the task runs on the global region instead, so a command sent for that player still runs.
     *
     * @param entity the entity whose scheduler runs the task
     * @param task   the task, given its own handle
     */
    void runAtEntity(@NotNull Entity entity, @NotNull Consumer<MenuTask> task);

    /**
     * Runs a task on the thread that owns the entity after a delay. The task does not run if the entity is removed
     * first; if it is already removed, the returned task reports itself cancelled.
     *
     * @param entity the entity whose scheduler runs the task
     * @param task   the task
     * @param delay  the delay in ticks; values below 1 count as 1
     * @return the scheduled task
     */
    MenuTask runAtEntityLater(@NotNull Entity entity, @NotNull Runnable task, long delay);

    /**
     * Runs a task on the thread that owns the entity after a delay. The task does not run if the entity is removed
     * first; if it is already removed, the returned task reports itself cancelled.
     *
     * @param entity the entity whose scheduler runs the task
     * @param task   the task, given its own handle
     * @param delay  the delay in ticks; values below 1 count as 1
     * @return the scheduled task
     */
    MenuTask runAtEntityLater(@NotNull Entity entity, @NotNull Consumer<MenuTask> task, long delay);

    /**
     * Runs a task repeatedly on the thread that owns the entity, until the task is cancelled or the entity removed.
     *
     * @param entity the entity whose scheduler runs the task
     * @param task   the task
     * @param delay  the delay before the first run, in ticks; values below 1 count as 1
     * @param period the time between runs, in ticks; values below 1 count as 1
     * @return the scheduled task
     */
    MenuTask runAtEntityTimer(@NotNull Entity entity, @NotNull Runnable task, long delay, long period);

    /**
     * Runs a task repeatedly on the thread that owns the entity, until the task is cancelled or the entity removed.
     *
     * @param entity the entity whose scheduler runs the task
     * @param task   the task, given its own handle
     * @param delay  the delay before the first run, in ticks; values below 1 count as 1
     * @param period the time between runs, in ticks; values below 1 count as 1
     * @return the scheduled task
     */
    MenuTask runAtEntityTimer(@NotNull Entity entity, @NotNull Consumer<MenuTask> task, long delay, long period);

    /**
     * Runs a task repeatedly on the thread that owns the entity; times are rounded down to whole ticks (at least one).
     *
     * @param entity the entity whose scheduler runs the task
     * @param task   the task
     * @param delay  the delay before the first run
     * @param period the time between runs
     * @param unit   the unit of the delay and period
     * @return the scheduled task
     */
    MenuTask runAtEntityTimer(@NotNull Entity entity, @NotNull Runnable task, long delay, long period, @NotNull TimeUnit unit);

    /**
     * Runs a task on the thread that owns the location's region.
     *
     * @param location the location whose region runs the task
     * @param task     the task, given its own handle
     */
    void runAtLocation(@NotNull Location location, @NotNull Consumer<MenuTask> task);

    /**
     * Runs a task on the thread that owns the location's region after a delay.
     *
     * @param location the location whose region runs the task
     * @param task     the task
     * @param delay    the delay in ticks; values below 1 count as 1
     * @return the scheduled task
     */
    MenuTask runAtLocationLater(@NotNull Location location, @NotNull Runnable task, long delay);

    /**
     * Teleports an entity asynchronously, as Folia requires.
     *
     * @param entity   the entity to teleport
     * @param location the destination
     * @return a future completed with whether the teleport succeeded
     */
    @NotNull
    CompletableFuture<Boolean> teleportAsync(@NotNull Entity entity, @NotNull Location location);

    /**
     * Cancels every task zMenu scheduled.
     */
    void cancelAllTasks();

}
