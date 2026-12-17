package fr.maxlego08.menu.inventory.hidden;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HiddenInventoryStateTest {

    @Test
    void aNewStateHidesNothing() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        assertFalse(state.isHiding());
        assertNull(state.hidden(0));
        assertTrue(state.hiddenSlots().isEmpty());
        assertFalse(state.isOpening());
        assertTrue(state.drainPending().isEmpty());
        assertNull(state.topSize(1));
    }

    @Test
    void hideShowsTheItemInPlaceOfTheSlot() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(4, "air");
        state.hide(4, "button");
        assertTrue(state.isHiding());
        assertEquals("button", state.hidden(4));
        assertEquals(Map.of(4, "button"), state.hiddenSlots());
        assertFalse(state.isOpening());
    }

    @Test
    void hiddenSlotsIsReadOnly() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(4, "air");
        Map<Integer, String> view = state.hiddenSlots();
        assertThrows(UnsupportedOperationException.class, () -> view.put(5, "air"));
    }

    @Test
    void hideLaterHidesAndKeepsTheSlotUntilTheMenuIsOpen() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hideLater(1, "air");
        state.hideLater(2, "air");
        state.hideLater(1, "button");
        assertTrue(state.isOpening());
        assertEquals("button", state.hidden(1));
        assertEquals(Map.of(1, "button", 2, "air"), state.drainPending());
        assertFalse(state.isOpening());
        assertTrue(state.drainPending().isEmpty());
        assertEquals(Map.of(1, "button", 2, "air"), state.hiddenSlots());
    }

    @Test
    void hideDuringTheOpeningIsNotKeptForLater() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hideLater(1, "air");
        state.hide(5, "button");
        assertEquals(Map.of(1, "air"), state.drainPending());
        assertEquals("button", state.hidden(5));
    }

    @Test
    void clearPendingEndsTheOpeningAndKeepsTheSlotsHidden() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hideLater(1, "air");
        state.clearPending();
        assertFalse(state.isOpening());
        assertTrue(state.drainPending().isEmpty());
        assertEquals("air", state.hidden(1));
    }

    @Test
    void clearHiddenSlotsKeepsTheWindowSizes() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(1, "air");
        state.rememberTopSize(3, 54);
        state.clearHiddenSlots();
        assertFalse(state.isHiding());
        assertNull(state.hidden(1));
        assertEquals(54, state.topSize(3));
    }

    @Test
    void aResyncIsQueuedOnceUntilItIsDone() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        assertTrue(state.queueResync());
        assertFalse(state.queueResync());
        assertFalse(state.queueResync());
        state.resyncDone();
        assertTrue(state.queueResync());
    }

    @Test
    void clearForgetsEverything() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hideLater(1, "air");
        state.hide(2, "button");
        state.rememberTopSize(3, 27);
        state.clear();
        assertFalse(state.isHiding());
        assertFalse(state.isOpening());
        assertTrue(state.drainPending().isEmpty());
        assertNull(state.topSize(3));
    }
}
