package fr.maxlego08.menu.inventory.hidden;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Rewrites the content of outgoing inventory packets from a {@link HiddenInventoryState}, so a resync from the server
 * (a cancelled click, {@code Player#updateInventory()}, a state id mismatch) never shows the real items of a hidden
 * slot. Independent of the packet library: each hook reads its packet, asks here, and builds the packet again when
 * something changed.
 */
public final class HiddenInventoryRewriter {

    private HiddenInventoryRewriter() {
    }

    /**
     * A full content packet of a window. Remembers the top size of the window (any window but
     * {@link PlayerSlotMapping#PLAYER_WINDOW}) when something is hidden.
     *
     * @param items the slots of the window, never modified
     * @return a new list with the hidden slots replaced, or null when the packet must be sent as it is
     */
    public static <I> @Nullable List<I> rewriteContent(@NotNull HiddenInventoryState<I> state, int windowId, @NotNull List<I> items) {
        if (!state.isHiding()) return null;

        int topSize = windowId == PlayerSlotMapping.PLAYER_WINDOW ? 0 : items.size() - PlayerSlotMapping.STORAGE_SIZE;
        if (topSize < 0) return null;
        if (windowId != PlayerSlotMapping.PLAYER_WINDOW) state.rememberTopSize(windowId, topSize);

        List<I> rewritten = null;
        for (Map.Entry<Integer, I> entry : state.hiddenSlots().entrySet()) {
            int index = PlayerSlotMapping.toWindowIndex(windowId, topSize, entry.getKey());
            if (index < 0 || index >= items.size()) continue;
            if (rewritten == null) rewritten = new ArrayList<>(items);
            rewritten.set(index, entry.getValue());
        }
        return rewritten;
    }

    /**
     * A slot packet of a window: {@link PlayerSlotMapping#PLAYER_WINDOW}, {@link PlayerSlotMapping#PLAYER_INVENTORY}
     * (where {@code slot} is a player inventory slot) or a window whose content packet was seen.
     *
     * @return the item to send instead, or null when the packet must be sent as it is
     */
    public static <I> @Nullable I rewriteSlot(@NotNull HiddenInventoryState<I> state, int windowId, int slot) {
        if (!state.isHiding()) return null;

        int playerSlot;
        if (windowId == PlayerSlotMapping.PLAYER_WINDOW) {
            playerSlot = PlayerSlotMapping.fromWindowIndex(0, slot);
        } else if (windowId == PlayerSlotMapping.PLAYER_INVENTORY) {
            playerSlot = slot;
        } else {
            Integer topSize = state.topSize(windowId);
            if (topSize == null) return null;
            playerSlot = PlayerSlotMapping.fromWindowIndex(topSize, slot);
        }
        return playerSlot < 0 ? null : state.hidden(playerSlot);
    }

    /**
     * A player inventory slot packet ({@code ClientboundSetPlayerInventoryPacket}), whose slot is a player inventory
     * slot.
     *
     * @return the item to send instead, or null when the packet must be sent as it is
     */
    public static <I> @Nullable I rewritePlayerSlot(@NotNull HiddenInventoryState<I> state, int slot) {
        return state.hidden(slot);
    }
}
