package fr.maxlego08.menu.view;

import fr.maxlego08.menu.api.button.Button;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * The {@link SlotState} of every slot of a view, by the slot's index in the view: the menu slots, then the player
 * inventory slots after them (see {@code AnimationSlots}). One index per slot, so a menu slot and the player inventory
 * slot of the same number never share a state.
 */
final class SlotStates {

    private final Map<Integer, SlotState> states = new ConcurrentHashMap<>();

    /**
     * @return the state of a slot, created when it has none
     */
    @NotNull SlotState get(int index) {
        return this.states.computeIfAbsent(index, ignored -> new SlotState());
    }

    /**
     * @return the state of a slot, null when it has none
     */
    @Nullable SlotState find(int index) {
        return this.states.get(index);
    }

    /**
     * @return true when a button is shown in the slot
     */
    boolean hasButton(int index) {
        SlotState state = this.states.get(index);
        return state != null && state.button() != null;
    }

    /**
     * Runs an action for every slot showing a button.
     */
    void forEachButton(@NotNull BiConsumer<Integer, Button> action) {
        this.states.forEach((index, state) -> {
            Button button = state.button();
            if (button != null) action.accept(index, button);
        });
    }

    /**
     * Stops the refresh timer of every slot.
     */
    void cancelTimers() {
        this.states.values().forEach(SlotState::cancelTimer);
    }

    /**
     * Stops every timer and forgets every slot, when the view closes.
     */
    void clear() {
        this.cancelTimers();
        this.states.clear();
    }
}
