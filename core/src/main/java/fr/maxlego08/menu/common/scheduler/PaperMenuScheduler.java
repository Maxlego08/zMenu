package fr.maxlego08.menu.common.scheduler;

import fr.maxlego08.menu.api.scheduler.MenuScheduler;
import fr.maxlego08.menu.api.scheduler.MenuTask;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * The {@link MenuScheduler} of zMenu, on Paper's global region, entity, region and async schedulers.
 */
public class PaperMenuScheduler implements MenuScheduler {

    private static final long MILLISECONDS_PER_TICK = 50L;

    private final Plugin plugin;
    private final boolean folia;

    public PaperMenuScheduler(@NotNull Plugin plugin) {
        this.plugin = plugin;
        this.folia = detectFolia();
    }

    private static boolean detectFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException exception) {
            return false;
        }
    }

    private static long ticks(long ticks) {
        return Math.max(1L, ticks);
    }

    private static Consumer<ScheduledTask> consumer(@NotNull Consumer<MenuTask> task) {
        return scheduledTask -> task.accept(new Task(scheduledTask));
    }

    private static Consumer<ScheduledTask> consumer(@NotNull Runnable task) {
        return scheduledTask -> task.run();
    }

    @Override
    public boolean isFolia() {
        return this.folia;
    }

    @Override
    public void run(@NotNull Consumer<MenuTask> task) {
        Bukkit.getGlobalRegionScheduler().run(this.plugin, consumer(task));
    }

    @Override
    public void runNextTick(@NotNull Consumer<MenuTask> task) {
        Bukkit.getGlobalRegionScheduler().run(this.plugin, consumer(task));
    }

    @Override
    public MenuTask runLater(@NotNull Runnable task, long delay) {
        return new Task(Bukkit.getGlobalRegionScheduler().runDelayed(this.plugin, consumer(task), ticks(delay)));
    }

    @Override
    public MenuTask runLater(@NotNull Consumer<MenuTask> task, long delay) {
        return new Task(Bukkit.getGlobalRegionScheduler().runDelayed(this.plugin, consumer(task), ticks(delay)));
    }

    @Override
    public MenuTask runLater(@NotNull Runnable task, long delay, @NotNull TimeUnit unit) {
        return this.runLater(task, unit.toMillis(delay) / MILLISECONDS_PER_TICK);
    }

    @Override
    public MenuTask runTimer(@NotNull Runnable task, long delay, long period) {
        return new Task(Bukkit.getGlobalRegionScheduler().runAtFixedRate(this.plugin, consumer(task), ticks(delay), ticks(period)));
    }

    @Override
    public MenuTask runTimer(@NotNull Runnable task, long delay, long period, @NotNull TimeUnit unit) {
        return this.runTimer(task, unit.toMillis(delay) / MILLISECONDS_PER_TICK, unit.toMillis(period) / MILLISECONDS_PER_TICK);
    }

    @Override
    public void runAsync(@NotNull Consumer<MenuTask> task) {
        Bukkit.getAsyncScheduler().runNow(this.plugin, consumer(task));
    }

    @Override
    public MenuTask runLaterAsync(@NotNull Runnable task, long delay) {
        return this.runLaterAsync(task, delay * MILLISECONDS_PER_TICK, TimeUnit.MILLISECONDS);
    }

    @Override
    public MenuTask runLaterAsync(@NotNull Runnable task, long delay, @NotNull TimeUnit unit) {
        return new Task(Bukkit.getAsyncScheduler().runDelayed(this.plugin, consumer(task), Math.max(1L, delay), unit));
    }

    @Override
    public MenuTask runTimerAsync(@NotNull Runnable task, long delay, long period) {
        return this.runTimerAsync(task, delay * MILLISECONDS_PER_TICK, period * MILLISECONDS_PER_TICK, TimeUnit.MILLISECONDS);
    }

    @Override
    public MenuTask runTimerAsync(@NotNull Runnable task, long delay, long period, @NotNull TimeUnit unit) {
        return new Task(Bukkit.getAsyncScheduler().runAtFixedRate(this.plugin, consumer(task), Math.max(1L, delay), Math.max(1L, period), unit));
    }

    @Override
    public void runAtEntity(@NotNull Entity entity, @NotNull Consumer<MenuTask> task) {
        Runnable onGlobalRegion = () -> Bukkit.getGlobalRegionScheduler().run(this.plugin, consumer(task));
        if (entity.getScheduler().run(this.plugin, consumer(task), onGlobalRegion) == null) {
            onGlobalRegion.run();
        }
    }

    @Override
    public MenuTask runAtEntityLater(@NotNull Entity entity, @NotNull Runnable task, long delay) {
        return Task.of(entity.getScheduler().runDelayed(this.plugin, consumer(task), null, ticks(delay)));
    }

    @Override
    public MenuTask runAtEntityLater(@NotNull Entity entity, @NotNull Consumer<MenuTask> task, long delay) {
        return Task.of(entity.getScheduler().runDelayed(this.plugin, consumer(task), null, ticks(delay)));
    }

    @Override
    public MenuTask runAtEntityTimer(@NotNull Entity entity, @NotNull Runnable task, long delay, long period) {
        return Task.of(entity.getScheduler().runAtFixedRate(this.plugin, consumer(task), null, ticks(delay), ticks(period)));
    }

    @Override
    public MenuTask runAtEntityTimer(@NotNull Entity entity, @NotNull Consumer<MenuTask> task, long delay, long period) {
        return Task.of(entity.getScheduler().runAtFixedRate(this.plugin, consumer(task), null, ticks(delay), ticks(period)));
    }

    @Override
    public MenuTask runAtEntityTimer(@NotNull Entity entity, @NotNull Runnable task, long delay, long period, @NotNull TimeUnit unit) {
        return this.runAtEntityTimer(entity, task, unit.toMillis(delay) / MILLISECONDS_PER_TICK, unit.toMillis(period) / MILLISECONDS_PER_TICK);
    }

    @Override
    public void runAtLocation(@NotNull Location location, @NotNull Consumer<MenuTask> task) {
        Bukkit.getRegionScheduler().run(this.plugin, location, consumer(task));
    }

    @Override
    public MenuTask runAtLocationLater(@NotNull Location location, @NotNull Runnable task, long delay) {
        return new Task(Bukkit.getRegionScheduler().runDelayed(this.plugin, location, consumer(task), ticks(delay)));
    }

    @Override
    public @NotNull CompletableFuture<Boolean> teleportAsync(@NotNull Entity entity, @NotNull Location location) {
        return entity.teleportAsync(location);
    }

    @Override
    public void cancelAllTasks() {
        Bukkit.getGlobalRegionScheduler().cancelTasks(this.plugin);
        Bukkit.getAsyncScheduler().cancelTasks(this.plugin);
    }

    /**
     * A task of Paper's schedulers, or none when the entity was removed before it could be scheduled.
     */
    private record Task(@Nullable ScheduledTask task) implements MenuTask {

        private static Task of(@Nullable ScheduledTask task) {
            return new Task(task);
        }

        @Override
        public void cancel() {
            if (this.task != null) this.task.cancel();
        }

        @Override
        public boolean isCancelled() {
            return this.task == null || this.task.isCancelled();
        }
    }
}
