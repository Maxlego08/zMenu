package fr.maxlego08.menu.view;

import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.animation.compile.AnimationCompiler;
import fr.maxlego08.menu.animation.compile.AnimationStep;
import fr.maxlego08.menu.animation.compile.CompiledAnimation;
import fr.maxlego08.menu.animation.compile.StepAction;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.animation.slot.*;
import fr.maxlego08.menu.api.animation.slot.settings.AnimationVariant;
import fr.maxlego08.menu.api.animation.slot.settings.ButtonAnimationSettings;
import fr.maxlego08.menu.api.animation.slot.settings.SlotAnimationGroup;
import fr.maxlego08.menu.api.animation.slot.settings.SlotAnimationSettings;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.event.AnimationEndEvent;
import fr.maxlego08.menu.api.event.AnimationStartEvent;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.scheduler.MenuTask;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Plays the slot animations of a view: the opening and closing animations and the ones started by an action. One
 * plays at a time; the slots it has not handed back yet belong to it.
 */
final class SlotAnimator {

    private final ContainerMenuView view;
    final Set<Integer> slotsOwnedByAnimation = ConcurrentHashMap.newKeySet();
    private volatile RunningAnimation runningAnimation;

    SlotAnimator(ContainerMenuView view) {
        this.view = view;
    }

    /**
     * Stops the animation playing, without applying what is left, when the view closes.
     */
    void stopRunning() {
        RunningAnimation running = this.runningAnimation;
        if (running != null) running.stop(false);
    }

    /**
     * Shows an item put in a slot the animation has not revealed yet once it reveals it, and draws over it meanwhile.
     */
    void revealLater(int slot, ItemStack itemStack) {
        RunningAnimation running = this.runningAnimation;
        if (running != null && running.replaceItemToReveal(slot, itemStack)) {
            running.redrawSlot(slot);
        }
    }

    /**
     * Plays the opening animation of the inventory, if it has one and this.view open is a genuine one.
     */
    void playOpenAnimation() {
        if (!(this.view.inventory instanceof ContainerMenu containerInventory)) return;

        SlotAnimationSettings settings = containerInventory.getSlotAnimation();
        if (settings == null) return;

        if (this.view.getOpenCause().keepsTheMenu()) return;

        AnimationPlayMode playMode = settings.play();
        boolean tracksPlays = playMode.isOnce() || settings.cooldown() > 0;
        String historyKey = tracksPlays ? this.getAnimationHistoryKey() : null;
        AnimationHistory history = this.view.plugin.getInventoryManager().getAnimationManager().getHistory();

        boolean historyInDatabase = settings.needsPersistence();
        if (historyInDatabase && !history.isLoaded(this.view.player)) return;

        if (tracksPlays) {
            Long lastPlayedAt = historyInDatabase
                    ? history.getPlayedAt(this.view.player, historyKey)
                    : (history.hasPlayedThisSession(this.view.player, historyKey) ? 0L : null);

            if (!playMode.canPlay(lastPlayedAt, System.currentTimeMillis(), settings.cooldown())) return;
        }

        long duration = this.playAnimation(new Animation(this.view.inventory.key(), settings), AnimationPlayback.REVEAL, settings.freeze());

        if (!tracksPlays || duration <= 0) return;

        if (historyInDatabase) {
            history.markPlayed(this.view.player, historyKey, System.currentTimeMillis());
        } else {
            history.markPlayedThisSession(this.view.player, historyKey);
        }
    }

    long playAnimation(@NotNull Animation animation, @NotNull AnimationPlayback playback) {
        return this.playAnimation(animation, playback, playback == AnimationPlayback.REVEAL && animation.settings().freeze());
    }

    void stopAnimation() {
        RunningAnimation running = this.runningAnimation;
        if (running != null) running.skipToEnd();
    }

    void closeWithAnimation(@NotNull Runnable whenDone) {
        if (this.view.isClosed() || !(this.view.inventory instanceof ContainerMenu containerInventory)) {
            whenDone.run();
            return;
        }

        SlotAnimationSettings settings = containerInventory.getCloseAnimation();
        if (settings == null) {
            whenDone.run();
            return;
        }

        this.stopAnimation();

        Runnable onEnd = () -> {
            if (this.view.isClosed()) return;
            whenDone.run();
        };

        long duration = this.playAnimation(new Animation(this.view.inventory.key(), settings),
                AnimationPlayback.CONCEAL, settings.freeze(), onEnd);

        if (duration <= 0) whenDone.run();
    }

    /**
     * Compiles an animation and starts playing it.
     *
     * <p>In {@link AnimationPlayback#REVEAL} the items that were just built are hidden and put back
     * step by step; the buttons are built normally first, so click handlers and refresh tasks are
     * registered as usual and only the displayed ItemStacks are withheld. In
     * {@link AnimationPlayback#OVERLAY} nothing is hidden and only the temporary items play.</p>
     */
    long playAnimation(@NotNull Animation animation, @NotNull AnimationPlayback playback, boolean freeze) {
        return this.playAnimation(animation, playback, freeze, null);
    }

    /**
     * Plays an animation, running {@code onEnd} exactly once when it ends however it ends. It is not
     * run when the animation refuses to play, which the returned duration of 0 says.
     */
    long playAnimation(@NotNull Animation animation, @NotNull AnimationPlayback playback, boolean freeze,
                               @Nullable Runnable onEnd) {
        SlotAnimationSettings settings = animation.settings();
        ItemStack[] contents = this.view.readAnimationSlotItems();

        int size = this.view.inventorySize();
        List<Integer> filledSlots = new ArrayList<>();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack itemStack = contents[slot];
            if (itemStack == null || itemStack.getType().isAir()) continue;

            if (AnimationSlots.isPlayer(size, slot) && !this.view.slotStates.hasButton(slot)) continue;

            filledSlots.add(slot);
        }

        Map<Integer, ButtonAnimationSettings> buttonSettingsBySlot = new HashMap<>();
        this.view.slotStates.forEachButton((slot, button) -> buttonSettingsBySlot.put(slot, button.getAnimationSettings()));

        AnimationContext context = new AnimationContext(contents.length, filledSlots, this.view.player, this.view.inventory,
                settings.seed().create(this.view.player == null ? null : this.view.player.getUniqueId(), animation.name()));
        if (!context.roll(settings.chance())) return 0;

        Requirement requirement = settings.requirement();
        if (requirement != null && !requirement.execute(MenuContext.of(this.view, this.view.player, null, new Placeholders(), MenuTrigger.ANIMATION))) return 0;

        AnimationVariant variant = context.pickVariant(settings.variants());
        if (variant != null) settings = variant.settings();

        this.view.perfDebug.start("animation.compile");
        CompiledAnimation compiled = AnimationCompiler.compile(contents.length, settings, filledSlots, buttonSettingsBySlot, playback, context);
        this.view.perfDebug.end();
        if (compiled.isEmpty()) return 0;

        long duration = compiled.duration();
        if (duration > Configuration.maxAnimationDuration) {
            Logger.info("The animation " + animation.name() + " lasts " + duration + "ms, over the configured maximum of " + Configuration.maxAnimationDuration + "ms. It plays, but it will not freeze the inventory.", Logger.LogType.WARNING);
            freeze = false;
        }

        AnimationStartEvent startEvent = new AnimationStartEvent(this.view.player, this.view, animation, playback, freeze);
        startEvent.call();
        if (startEvent.isCancelled()) return 0;
        freeze = startEvent.isFreeze();

        this.stopAnimation();

        List<AnimationStep> steps = compiled.steps();
        ItemStack[] itemsToReveal = contents.clone();

        RunningAnimation running = new RunningAnimation(animation, playback, steps, itemsToReveal, settings.endActions(), onEnd);
        this.runningAnimation = running;

        this.view.perfDebug.start("animation.hide");
        for (AnimationStep step : steps) {
            this.slotsOwnedByAnimation.add(step.slot());
            if (playback.hidesButtons() && step.action() == StepAction.REVEAL) {
                this.view.setAnimationSlotItem(step.slot(), null);
            }
        }
        this.view.perfDebug.end();

        if (freeze) {
            this.view.setFrozen(true);
        }

        this.runAnimationActions(settings.startActions());

        long startedAt = System.currentTimeMillis();
        long periodTicks = toTicks(this.getTimerPeriodMillis(settings, steps));

        running.timer = this.view.plugin.getScheduler().runAtEntityTimer(this.view.player, () -> {

            if (this.view.isClosed()) {
                running.stop(false);
                return;
            }

            running.applyStepsDueBy(System.currentTimeMillis() - startedAt);
        }, 1, periodTicks);

        return duration;
    }

    static long toTicks(long milliseconds) {
        return Math.max(1, milliseconds / 50);
    }

    private final class RunningAnimation {

        private final Animation animation;
        private final AnimationPlayback playback;
        private final List<AnimationStep> steps;
        private final ItemStack[] itemsToReveal;
        private final ItemStack[] drawnItems;

        private final AtomicInteger nextStepIndex = new AtomicInteger();

        private volatile MenuTask timer;
        private final AtomicBoolean stopped = new AtomicBoolean();
        private final ProtectedItemCache protectedItems = new ProtectedItemCache(SlotAnimator.this.view.plugin);

        private final List<Action> endActions;
        
        private final Runnable onEnd;

        private RunningAnimation(Animation animation, AnimationPlayback playback, List<AnimationStep> steps,
                                 ItemStack[] itemsToReveal, List<Action> endActions, @Nullable Runnable onEnd) {
            this.onEnd = onEnd;
            this.animation = animation;
            this.playback = playback;
            this.steps = steps;
            this.itemsToReveal = itemsToReveal;
            this.drawnItems = playback.hidesButtons() ? new ItemStack[itemsToReveal.length] : itemsToReveal.clone();
            this.endActions = endActions;
        }

        /**
         * Records what the animation has just drawn in a slot.
         */
        private void recordDrawn(int slot, ItemStack itemStack) {
            if (slot >= 0 && slot < this.drawnItems.length) this.drawnItems[slot] = itemStack;
        }

        /**
         * Puts back whatever the animation is showing in a slot, over anything else written there.
         */
        private void redrawSlot(int slot) {
            if (slot >= 0 && slot < this.drawnItems.length) SlotAnimator.this.view.setAnimationSlotItem(slot, this.drawnItems[slot]);
        }

        /**
         * Returns whether a slot still holds what the animation last drew there.
         *
         * <p>It does not when a player has put something in it, which they can do on a draggable
         * button of a menu that does not freeze. Their item is theirs: the animation leaves the slot
         * alone rather than replacing it with the one it was going to reveal.</p>
         */
        private boolean isSlotAsDrawn(int slot) {
            if (slot < 0 || slot >= this.drawnItems.length) return true;

            ItemStack current = SlotAnimator.this.view.getAnimationSlotItem(slot);
            ItemStack expected = this.drawnItems[slot];

            if (current == null || current.getType().isAir()) return expected == null;
            return expected != null && current.isSimilar(expected);
        }

        /**
         * Replaces what will be displayed for a slot this animation has not revealed yet.
         *
         * @return true if the slot belongs to this animation
         */
        boolean replaceItemToReveal(int slot, ItemStack itemStack) {
            if (this.stopped.get() || slot < 0 || slot >= this.itemsToReveal.length) return false;
            if (!SlotAnimator.this.slotsOwnedByAnimation.contains(slot)) return false;

            this.itemsToReveal[slot] = itemStack;
            return true;
        }

        /**
         * Applies every step whose time has come.
         */
        private void applyStepsDueBy(long elapsed) {
            if (this.stopped.get()) return;

            boolean soundPlayed = false;

            int index = this.nextStepIndex.get();
            while (index < this.steps.size() && this.steps.get(index).time() <= elapsed) {
                soundPlayed |= SlotAnimator.this.applyAnimationStep(this.steps.get(index), this.itemsToReveal, !soundPlayed);
                index++;
            }
            this.nextStepIndex.set(index);

            if (index >= this.steps.size()) this.stop(true);
        }

        /**
         * Applies everything that is left, at once, and stops.
         */
        private void skipToEnd() {
            if (this.stopped.get()) return;

            for (int index = this.nextStepIndex.getAndSet(this.steps.size()); index < this.steps.size(); index++) {
                SlotAnimator.this.applyAnimationStep(this.steps.get(index), this.itemsToReveal, false);
            }
            this.stop(false);
        }

        private void stop(boolean completed) {
            if (!this.stopped.compareAndSet(false, true)) return;

            if (this.timer != null) {
                this.timer.cancel();
            }
            if (SlotAnimator.this.runningAnimation == this) {
                SlotAnimator.this.runningAnimation = null;
            }

            SlotAnimator.this.slotsOwnedByAnimation.clear();
            SlotAnimator.this.view.setFrozen(false);

            new AnimationEndEvent(SlotAnimator.this.view.player, SlotAnimator.this.view, this.animation, this.playback, completed).call();
            SlotAnimator.this.runAnimationActions(this.endActions);

            if (this.onEnd != null) this.onEnd.run();
        }
    }

    /**
     * Replaces what the animation will display for a slot it currently owns.
     *
     * <p>An item may be finished after the animation started: the texture of a head is looked up off
     * the main thread and lands whenever it lands. Without this.view the animation would reveal the copy
     * it took before that happened.</p>
     *
     * @param slot      the slot, in the space of the animation
     * @param itemStack the item to display when the slot is revealed
     * @return true if the animation owns the slot and was updated
     */
    boolean replaceItemToReveal(int slot, ItemStack itemStack) {
        RunningAnimation running = this.runningAnimation;
        return running != null && running.replaceItemToReveal(slot, itemStack);
    }

    /**
     * Runs the actions an animation attached to its start or to its end.
     *
     * <p>Always on the thread of the player, since an animation may end from a timer, from a click
     * taking over, or from the inventory closing.</p>
     */
    private void runAnimationActions(List<Action> actions) {
        if (actions.isEmpty() || this.view.player == null) return;

        this.view.plugin.getScheduler().runAtEntity(this.view.player, w -> {
            Placeholders placeholders = new Placeholders();
            actions.forEach(action -> action.preExecute(MenuContext.of(this.view, this.view.player, null, placeholders, MenuTrigger.ANIMATION)));
        });
    }

    /**
     * Applies one step of the animation.
     *
     * @param allowSound whether the step may play its sound
     * @return true if it played one
     */
    private boolean applyAnimationStep(AnimationStep step, ItemStack[] itemsToReveal, boolean allowSound) {
        int slot = step.slot();

        boolean soundPlayed = false;
        if (allowSound && step.sound() != null && this.view.player != null) {
            step.sound().play(this.view.player);
            soundPlayed = true;
        }

        RunningAnimation running = this.runningAnimation;

        boolean slotAsDrawn = running == null || running.isSlotAsDrawn(slot);

        switch (step.action()) {
            case REVEAL -> {
                if (slotAsDrawn) {
                    this.view.setAnimationSlotItem(slot, itemsToReveal[slot]);
                    if (running != null) running.recordDrawn(slot, itemsToReveal[slot]);
                }
                this.slotsOwnedByAnimation.remove(slot);
            }
            case SET -> {
                MenuItem itemStack = step.item();
                if (itemStack != null && slotAsDrawn) {
                    ItemStack built = itemStack.build(this.view.getTargetPlayer(), step.useCache(), this.view.openPlaceholders);
                    ItemStack protectedItem = running != null
                            ? running.protectedItems.protect(itemStack, built)
                            : this.view.plugin.getDupeManager().protectItem(built);

                    this.view.setAnimationSlotItem(slot, protectedItem);
                    if (running != null) running.recordDrawn(slot, protectedItem);
                }
            }
            case CLEAR -> {
                if (slotAsDrawn) {
                    this.view.setAnimationSlotItem(slot, null);
                    if (running != null) running.recordDrawn(slot, null);
                }
            }
        }
        return soundPlayed;
    }

    /**
     * Gets the key identifying this.view inventory in the per player animation state. The owning plugin
     * is part of it, so two plugins may ship a file with the same name.
     */
    private String getAnimationHistoryKey() {
        return AnimationHistory.key(this.view.inventory);
    }

    /**
     * Gets how often the animation task runs. Steps carry an absolute time, so this.view only decides the
     * granularity: it follows the shortest gap the animation actually asked for.
     *
     * <p>The groups are not enough on their own: the keyframes of a temporary item may be far closer
     * together than the interval of any group, and would otherwise arrive in clumps.</p>
     */
    private long getTimerPeriodMillis(SlotAnimationSettings settings, List<AnimationStep> steps) {
        long shortestGap = settings.defaults().interval();
        for (SlotAnimationGroup group : settings.groups().values()) {
            shortestGap = Math.min(shortestGap, group.interval());
        }

        long previousStepTime = -1;
        for (AnimationStep step : steps) {
            if (previousStepTime >= 0 && step.time() > previousStepTime) {
                shortestGap = Math.min(shortestGap, step.time() - previousStepTime);
            }
            previousStepTime = step.time();
        }
        return Math.max(1, shortestGap);
    }
}
