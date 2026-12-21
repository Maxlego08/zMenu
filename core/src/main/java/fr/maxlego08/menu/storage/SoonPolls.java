package fr.maxlego08.menu.storage;

import org.jetbrains.annotations.NotNull;

import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * The extra reads of a broker that reads its events every few seconds, while its server waits for
 * an answer: one at once, then one every {@link #STEP_MILLIS}.
 */
public final class SoonPolls {

    public static final long STEP_MILLIS = 250;
    private static final long MAX_DURATION_MILLIS = TimeUnit.SECONDS.toMillis(30);

    private SoonPolls() {
    }

    /**
     * Schedules the extra reads on the broker's own thread, so they never run at the same time as
     * its regular ones. Nothing is scheduled once the broker is stopped.
     *
     * @param durationMillis how long the server waits, at most {@link #MAX_DURATION_MILLIS}
     */
    public static void schedule(@NotNull ScheduledExecutorService poller, @NotNull Runnable poll, long durationMillis) {
        long duration = Math.min(Math.max(0, durationMillis), MAX_DURATION_MILLIS);
        try {
            for (long delay = 0; delay <= duration; delay += STEP_MILLIS) {
                poller.schedule(poll, delay, TimeUnit.MILLISECONDS);
            }
        } catch (RejectedExecutionException ignored) {
        }
    }
}
