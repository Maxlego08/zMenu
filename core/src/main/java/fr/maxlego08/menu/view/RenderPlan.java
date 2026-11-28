package fr.maxlego08.menu.view;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * What an asynchronous opening has prepared off the player's thread and still has to write: the inventory to create,
 * the fill items, the buttons with their items already built and the custom renders, in the order they were met.
 *
 * <p>The build thread only adds to it; the player's thread applies it once, after the build handed it over, so the
 * Bukkit inventory and the item maps of the view are only ever touched on the player's thread.</p>
 */
final class RenderPlan {

    private final List<Runnable> writes = new ArrayList<>();
    private boolean applied;

    /**
     * Queues a write, to run on the player's thread when the plan is applied.
     */
    void add(@NotNull Runnable write) {
        if (this.applied) throw new IllegalStateException("The render plan was already applied");
        this.writes.add(write);
    }

    /**
     * Runs every write in order. Called once, on the player's thread.
     */
    void apply() {
        if (this.applied) return;
        this.applied = true;
        for (Runnable write : List.copyOf(this.writes)) write.run();
        this.writes.clear();
    }
}
