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
     * @return true when the server is Folia
     */
    boolean isFolia();

    /**
     * Runs a task on the global region, on the next tick.
     */
    void run(@NotNull Consumer<MenuTask> task);

    /**
     * Runs a task on the global region, on the next tick.
     */
    void runNextTick(@NotNull Consumer<MenuTask> task);

    MenuTask runLater(@NotNull Runnable task, long delay);

    MenuTask runLater(@NotNull Consumer<MenuTask> task, long delay);

    MenuTask runLater(@NotNull Runnable task, long delay, @NotNull TimeUnit unit);

    MenuTask runTimer(@NotNull Runnable task, long delay, long period);

    MenuTask runTimer(@NotNull Runnable task, long delay, long period, @NotNull TimeUnit unit);

    /**
     * Runs a task off the server threads, now.
     */
    void runAsync(@NotNull Consumer<MenuTask> task);

    MenuTask runLaterAsync(@NotNull Runnable task, long delay);

    MenuTask runLaterAsync(@NotNull Runnable task, long delay, @NotNull TimeUnit unit);

    MenuTask runTimerAsync(@NotNull Runnable task, long delay, long period);

    MenuTask runTimerAsync(@NotNull Runnable task, long delay, long period, @NotNull TimeUnit unit);

    /**
     * Runs a task on the thread that owns the entity, on the next tick. If the entity is removed first (a player who
     * logged out), the task runs on the global region instead, so a command sent for that player still runs.
     */
    void runAtEntity(@NotNull Entity entity, @NotNull Consumer<MenuTask> task);

    MenuTask runAtEntityLater(@NotNull Entity entity, @NotNull Runnable task, long delay);

    MenuTask runAtEntityLater(@NotNull Entity entity, @NotNull Consumer<MenuTask> task, long delay);

    MenuTask runAtEntityTimer(@NotNull Entity entity, @NotNull Runnable task, long delay, long period);

    MenuTask runAtEntityTimer(@NotNull Entity entity, @NotNull Consumer<MenuTask> task, long delay, long period);

    MenuTask runAtEntityTimer(@NotNull Entity entity, @NotNull Runnable task, long delay, long period, @NotNull TimeUnit unit);

    /**
     * Runs a task on the thread that owns the location's region.
     */
    void runAtLocation(@NotNull Location location, @NotNull Consumer<MenuTask> task);

    MenuTask runAtLocationLater(@NotNull Location location, @NotNull Runnable task, long delay);

    @NotNull
    CompletableFuture<Boolean> teleportAsync(@NotNull Entity entity, @NotNull Location location);

    /**
     * Cancels every task zMenu scheduled.
     */
    void cancelAllTasks();

}
