package fr.maxlego08.menu.inventory.hidden;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;

class HiddenInventoryRewriterTest {

    private static List<String> window(int size) {
        List<String> items = new ArrayList<>(size);
        for (int index = 0; index < size; index++) items.add("real-" + index);
        return items;
    }

    @Test
    void nothingHiddenLeavesEveryPacketAsItIs() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        assertNull(HiddenInventoryRewriter.rewriteContent(state, 1, window(90)));
        assertNull(HiddenInventoryRewriter.rewriteContent(state, PlayerSlotMapping.PLAYER_WINDOW, window(46)));
        assertNull(HiddenInventoryRewriter.rewriteSlot(state, PlayerSlotMapping.PLAYER_WINDOW, 36));
        assertNull(HiddenInventoryRewriter.rewriteSlot(state, PlayerSlotMapping.PLAYER_INVENTORY, 0));
        assertNull(HiddenInventoryRewriter.rewritePlayerSlot(state, 0));
    }

    @Test
    void containerContentShowsTheHiddenSlotsAfterTheTopInventory() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(0, "button");
        state.hide(9, "air");
        List<String> items = Collections.unmodifiableList(window(90));

        List<String> rewritten = HiddenInventoryRewriter.rewriteContent(state, 3, items);

        assertNotNull(rewritten);
        assertNotSame(items, rewritten);
        assertEquals(90, rewritten.size());
        assertEquals("button", rewritten.get(81));
        assertEquals("air", rewritten.get(54));
        for (int index = 0; index < 90; index++) {
            if (index != 81 && index != 54) assertEquals("real-" + index, rewritten.get(index));
        }
        assertEquals("real-81", items.get(81));
        assertEquals(54, state.topSize(3));
    }

    @Test
    void playerWindowContentShowsHotbarArmorAndOffhand() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(0, "hotbar");
        state.hide(36, "boots");
        state.hide(PlayerSlotMapping.OFFHAND_SLOT, "offhand");

        List<String> rewritten = HiddenInventoryRewriter.rewriteContent(state, PlayerSlotMapping.PLAYER_WINDOW, window(46));

        assertNotNull(rewritten);
        assertEquals("hotbar", rewritten.get(36));
        assertEquals("boots", rewritten.get(8));
        assertEquals("offhand", rewritten.get(45));
        assertEquals("real-0", rewritten.get(0));
        assertNull(state.topSize(PlayerSlotMapping.PLAYER_WINDOW));
    }

    @Test
    void containerContentWithOnlyTheOffhandHiddenIsLeftAsItIs() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(PlayerSlotMapping.OFFHAND_SLOT, "air");
        assertNull(HiddenInventoryRewriter.rewriteContent(state, 1, window(63)));
        assertEquals(27, state.topSize(1));
    }

    @Test
    void contentTooSmallForAPlayerInventoryIsLeftAsItIs() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(0, "air");
        assertNull(HiddenInventoryRewriter.rewriteContent(state, 5, window(10)));
        assertNull(state.topSize(5));
    }

    @Test
    void playerWindowSlotPacketIsRewritten() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(0, "button");
        state.hide(PlayerSlotMapping.OFFHAND_SLOT, "air");
        assertEquals("button", HiddenInventoryRewriter.rewriteSlot(state, PlayerSlotMapping.PLAYER_WINDOW, 36));
        assertEquals("air", HiddenInventoryRewriter.rewriteSlot(state, PlayerSlotMapping.PLAYER_WINDOW, 45));
        assertNull(HiddenInventoryRewriter.rewriteSlot(state, PlayerSlotMapping.PLAYER_WINDOW, 37));
        assertNull(HiddenInventoryRewriter.rewriteSlot(state, PlayerSlotMapping.PLAYER_WINDOW, 0));
    }

    @Test
    void playerInventorySlotPacketUsesThePlayerSlot() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(PlayerSlotMapping.OFFHAND_SLOT, "air");
        state.hide(3, "button");
        assertEquals("air", HiddenInventoryRewriter.rewriteSlot(state, PlayerSlotMapping.PLAYER_INVENTORY, 40));
        assertEquals("button", HiddenInventoryRewriter.rewriteSlot(state, PlayerSlotMapping.PLAYER_INVENTORY, 3));
        assertNull(HiddenInventoryRewriter.rewriteSlot(state, PlayerSlotMapping.PLAYER_INVENTORY, 4));
    }

    @Test
    void containerSlotPacketNeedsTheContentPacketOfItsWindow() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(9, "air");
        state.hide(0, "button");
        assertNull(HiddenInventoryRewriter.rewriteSlot(state, 2, 27));

        HiddenInventoryRewriter.rewriteContent(state, 2, window(63));

        assertEquals("air", HiddenInventoryRewriter.rewriteSlot(state, 2, 27));
        assertEquals("button", HiddenInventoryRewriter.rewriteSlot(state, 2, 54));
        assertNull(HiddenInventoryRewriter.rewriteSlot(state, 2, 5));
        assertNull(HiddenInventoryRewriter.rewriteSlot(state, 2, 28));
        assertNull(HiddenInventoryRewriter.rewriteSlot(state, 7, 27));
    }

    @Test
    void playerInventoryPacketIsRewritten() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(7, "button");
        assertEquals("button", HiddenInventoryRewriter.rewritePlayerSlot(state, 7));
        assertNull(HiddenInventoryRewriter.rewritePlayerSlot(state, 8));
    }

    @Test
    void shownAgainSlotsAreNoLongerRewritten() {
        HiddenInventoryState<String> state = new HiddenInventoryState<>();
        state.hide(7, "button");
        state.clearHiddenSlots();
        assertNull(HiddenInventoryRewriter.rewritePlayerSlot(state, 7));
        assertNull(HiddenInventoryRewriter.rewriteContent(state, PlayerSlotMapping.PLAYER_WINDOW, window(46)));
    }
}
