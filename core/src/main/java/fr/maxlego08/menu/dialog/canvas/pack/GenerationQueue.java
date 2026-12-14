package fr.maxlego08.menu.dialog.canvas.pack;

import org.jetbrains.annotations.NotNull;

import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Runs pack generations one at a time on an executor, merging the requests that arrive while one runs.
 * <p>
 * A request made while a generation runs is not lost and does not wait: it replaces the request waiting, if any,
 * and one more generation runs with its reason once the current one ends. However many requests come in during a
 * generation, at most one more follows it.
 */
public final class GenerationQueue {

    private final Executor executor;
    private final Consumer<String> generation;
    private final BooleanSupplier enabled;
    private final AtomicBoolean running = new AtomicBoolean();
    private final AtomicReference<String> pending = new AtomicReference<>();

    /**
     * @param executor   Runs the generations, off the server thread.
     * @param generation Generates the pack, for a reason.
     * @param enabled    False once the plugin is disabled: the requests waiting are dropped.
     */
    public GenerationQueue(@NotNull Executor executor, @NotNull Consumer<String> generation, @NotNull BooleanSupplier enabled) {
        this.executor = executor;
        this.generation = generation;
        this.enabled = enabled;
    }

    /**
     * Asks for a generation, from any thread. Returns at once.
     *
     * @param reason Why the pack is generated, for the console.
     */
    public void request(@NotNull String reason) {
        this.pending.set(reason);
        this.start();
    }

    private void start() {
        if (this.running.compareAndSet(false, true)) this.executor.execute(this::drain);
    }

    /**
     * Runs the waiting request until none is left, then lets the next request start a new task. A request made
     * after the last check either finds the flag cleared and starts a task, or is seen by the check that follows.
     */
    private void drain() {
        try {
            String reason;
            while ((reason = this.pending.getAndSet(null)) != null) {
                if (!this.enabled.getAsBoolean()) return;
                this.generation.accept(reason);
            }
        } finally {
            this.running.set(false);
            if (this.pending.get() != null && this.enabled.getAsBoolean()) this.start();
        }
    }
}
