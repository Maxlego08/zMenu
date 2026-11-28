package fr.maxlego08.menu.view;

import fr.maxlego08.menu.api.animation.slot.settings.idle.ButtonIdleAnimation;
import fr.maxlego08.menu.api.animation.slot.settings.idle.IdleFrame;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.scheduler.MenuTask;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Plays the idle animations of the buttons of a view, one cycle per button, until the view closes.
 */
final class IdleAnimator {

    private final ContainerMenuView view;
    private final Map<Integer, MenuTask> idleTasksBySlot = new ConcurrentHashMap<>();
    private final Map<Integer, IdleCycle> idleCycleBySlot = new ConcurrentHashMap<>();
    private final Map<Integer, IdleCycle> idleCyclesAwaitingRebuild = new ConcurrentHashMap<>();
    private volatile boolean useSharedIdleTimer;
    private final Set<IdleCycle> sharedIdleCycles = ConcurrentHashMap.newKeySet();
    private final Object sharedIdleLock = new Object();
    private MenuTask sharedIdleTimer;

    IdleAnimator(ContainerMenuView view) {
        this.view = view;
    }

    /**
     * Whether the cycles of the view share one timer instead of a task each.
     */
    void useSharedTimer(boolean useSharedTimer) {
        this.useSharedIdleTimer = useSharedTimer;
    }

    /**
     * Takes a slot away from its cycle before its button is built again; a rebuild with the same animation picks the
     * cycle up where it was.
     */
    void cancel(int slot) {
        IdleCycle cycle = this.idleCycleBySlot.get(slot);
        if (cycle != null) this.idleCyclesAwaitingRebuild.put(slot, cycle);
        this.releaseIdleSlot(slot);
    }

    /**
     * Stops every cycle, when the view closes.
     */
    void stop() {
        this.idleCycleBySlot.clear();
        this.idleCyclesAwaitingRebuild.clear();
        this.idleTasksBySlot.values().forEach(MenuTask::cancel);
        this.idleTasksBySlot.clear();

        synchronized (this.sharedIdleLock) {
            this.sharedIdleCycles.clear();
            if (this.sharedIdleTimer != null) {
                this.sharedIdleTimer.cancel();
                this.sharedIdleTimer = null;
            }
        }
    }

    /**
     * Cycles the items of an idle animation on one slot, for as long as the menu stays open.
     *
     * <p>This has nothing to do with the opening animation: there is no timeline and no freeze, the
     * button keeps working throughout. It only waits for the opening animation to hand the slot over
     * before touching it.</p>
     *
     * <p>Each frame lasts its own duration rather than the cycle running on one fixed period, so a
     * frame may be held while the next one only flashes past. A menu with few idle buttons gives
     * each a task of its own; one with {@link Configuration#sharedIdleTimerThreshold} or more drives
     * them all from a single timer, so a busy menu costs one task per viewer however many cycle.</p>
     *
     * <p>A button runs one cycle across all of its slots, so they change together and each frame
     * is built, protected and heard once, however many slots the button covers.</p>
     *
     * @param idleAnimation the animation to play
     * @param buttonSlots         the slots of the button, in the space of the animation
     * @param buttonItem     the real item of the button, put back when a cycle that does not loop ends
     */
    void start(ButtonIdleAnimation idleAnimation, List<Integer> buttonSlots, ItemStack buttonItem, boolean useCache) {
        IdleCycle previousCycle = this.findPreviousCycle(idleAnimation, buttonSlots);

        IdleCycle cycle = new IdleCycle(idleAnimation, List.copyOf(buttonSlots), buttonItem, useCache, previousCycle);
        for (int slot : cycle.buttonSlots) {
            this.releaseIdleSlot(slot);
            this.idleCyclesAwaitingRebuild.remove(slot);
            this.idleCycleBySlot.put(slot, cycle);
        }

        long firstFrameDelayMillis;
        if (previousCycle != null) {
            cycle.repaintLastFrame();
            firstFrameDelayMillis = Math.max(0, previousCycle.nextFrameAt - System.currentTimeMillis());
        } else {
            firstFrameDelayMillis = ThreadLocalRandom.current().nextLong(Math.max(1, idleAnimation.interval()));
        }
        this.scheduleIdleFrame(cycle, firstFrameDelayMillis);
    }

    /**
     * Finds the cycle a button ran before it was rebuilt, if it is the same animation.
     */
    @Nullable
    private IdleCycle findPreviousCycle(ButtonIdleAnimation idleAnimation, List<Integer> slots) {
        for (int slot : slots) {
            IdleCycle running = this.idleCycleBySlot.get(slot);
            if (running != null && running.animation == idleAnimation) return running;

            IdleCycle awaitingRebuild = this.idleCyclesAwaitingRebuild.get(slot);
            if (awaitingRebuild != null && awaitingRebuild.animation == idleAnimation) return awaitingRebuild;
        }
        return null;
    }

    /**
     * Runs the next frame of a cycle after a delay, on a task of its own or on the timer the menu
     * shares between its idle buttons.
     *
     * @param delayMillis milliseconds before the next frame
     */
    private void scheduleIdleFrame(IdleCycle cycle, long delayMillis) {
        cycle.nextFrameAt = System.currentTimeMillis() + delayMillis;

        if (this.useSharedIdleTimer) {
            this.addToSharedIdleTimer(cycle);
            return;
        }

        MenuTask task = this.view.getPlugin().getScheduler().runAtEntityLater(this.view.getPlayer(), () -> {
            long millisToNextFrame = cycle.showNextFrame();
            if (millisToNextFrame >= 0) this.scheduleIdleFrame(cycle, millisToNextFrame);
        }, SlotAnimator.toTicks(delayMillis));

        for (int slot : cycle.ownedSlots()) this.idleTasksBySlot.put(slot, task);
    }

    private void addToSharedIdleTimer(IdleCycle cycle) {
        synchronized (this.sharedIdleLock) {
            this.sharedIdleCycles.add(cycle);
            if (this.sharedIdleTimer == null) {
                this.sharedIdleTimer = this.view.getPlugin().getScheduler().runAtEntityTimer(this.view.getPlayer(), this::tickSharedIdleCycles, 1, 1);
            }
        }
    }

    /**
     * One tick of the timer shared by the idle buttons of a busy menu: each cycle whose frame is due
     * moves on, the others wait. Frames land on the tick rather than to the millisecond.
     */
    private void tickSharedIdleCycles() {
        long now = System.currentTimeMillis();

        for (IdleCycle cycle : this.sharedIdleCycles) {
            if (now < cycle.nextFrameAt) continue;

            long millisToNextFrame = cycle.showNextFrame();
            if (millisToNextFrame < 0) {
                this.sharedIdleCycles.remove(cycle);
                continue;
            }
            long dueOnSchedule = cycle.nextFrameAt + millisToNextFrame;
            cycle.nextFrameAt = dueOnSchedule > now ? dueOnSchedule : now + millisToNextFrame;
        }

        synchronized (this.sharedIdleLock) {
            if (this.sharedIdleCycles.isEmpty() && this.sharedIdleTimer != null) {
                this.sharedIdleTimer.cancel();
                this.sharedIdleTimer = null;
            }
        }
    }

    /**
     * Takes a slot away from whichever idle cycle owns it. The cycle keeps running for the other
     * slots of its button, and is only cancelled once it owns none.
     */
    private void releaseIdleSlot(int slot) {
        IdleCycle owner = this.idleCycleBySlot.remove(slot);
        MenuTask task = this.idleTasksBySlot.remove(slot);
        if (task != null && (owner == null || !this.idleCycleBySlot.containsValue(owner))) task.cancel();
    }

    private final class IdleCycle {

        private final ButtonIdleAnimation animation;
        private final List<Integer> buttonSlots;
        private final ItemStack buttonItem;
        private final boolean useCache;
        private final ProtectedItemCache protectedItems;

        private volatile int framesShown;
        private volatile long nextFrameAt;
        private volatile ItemStack paintedItem;

        private IdleCycle(ButtonIdleAnimation animation, List<Integer> buttonSlots, ItemStack buttonItem, boolean useCache,
                          @Nullable IdleCycle previousCycle) {
            this.animation = animation;
            this.buttonSlots = buttonSlots;
            this.buttonItem = buttonItem;
            this.useCache = useCache;

            if (previousCycle != null) {
                this.framesShown = previousCycle.framesShown;
                this.paintedItem = previousCycle.paintedItem;
                this.protectedItems = previousCycle.protectedItems;
            } else {
                this.protectedItems = new ProtectedItemCache(IdleAnimator.this.view.getPlugin());
            }
        }

        /**
         * Shows the next frame.
         *
         * @return milliseconds until the one after, or -1 when the cycle is over
         */
        private long showNextFrame() {
            ContainerMenuView menu = IdleAnimator.this.view;

            List<Integer> owned = this.ownedSlots();
            if (owned.isEmpty()) return -1;

            if (menu.isClosed()) {
                this.releaseSlots(owned);
                return -1;
            }

            for (int slot : owned) {
                if (menu.slotAnimator.slotsOwnedByAnimation.contains(slot)) {
                    this.paintedItem = null;
                    return this.animation.interval();
                }
            }

            if (this.animation.isOver(this.framesShown)) {
                this.releaseSlots(owned);
                for (int slot : owned) menu.setAnimationSlotItem(slot, this.buttonItem);
                this.paintedItem = null;
                return -1;
            }

            IdleFrame frame = this.animation.frame(this.framesShown, ThreadLocalRandom.current());

            ItemStack built = frame.item().build(menu.getTargetPlayer(), this.useCache, menu.openPlaceholders);
            ItemStack protectedItem = this.protectedItems.protect(frame, built);

            if (protectedItem != this.paintedItem) {
                for (int slot : owned) menu.setAnimationSlotItem(slot, protectedItem);
                this.paintedItem = protectedItem;
            }

            if (frame.sound() != null && menu.getPlayer() != null) {
                frame.sound().play(menu.getPlayer());
            }

            this.framesShown++;
            return frame.duration(this.animation.interval());
        }

        /**
         * Puts the frame last shown back on the slots, after a rebuild painted over it.
         */
        private void repaintLastFrame() {
            ItemStack lastFrame = this.paintedItem;
            if (lastFrame == null) return;

            List<Integer> owned = this.ownedSlots();
            for (int slot : owned) {
                if (IdleAnimator.this.view.slotAnimator.slotsOwnedByAnimation.contains(slot)) {
                    this.paintedItem = null;
                    return;
                }
            }
            for (int slot : owned) IdleAnimator.this.view.setAnimationSlotItem(slot, lastFrame);
        }

        private List<Integer> ownedSlots() {
            List<Integer> owned = new ArrayList<>(this.buttonSlots.size());
            for (int slot : this.buttonSlots) {
                if (IdleAnimator.this.idleCycleBySlot.get(slot) == this) owned.add(slot);
            }
            return owned;
        }

        private void releaseSlots(List<Integer> owned) {
            for (int slot : owned) {
                IdleAnimator.this.idleCycleBySlot.remove(slot, this);
                IdleAnimator.this.idleTasksBySlot.remove(slot);
            }
        }
    }
}
