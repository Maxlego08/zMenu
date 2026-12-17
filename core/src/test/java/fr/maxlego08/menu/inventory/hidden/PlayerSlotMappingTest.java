package fr.maxlego08.menu.inventory.hidden;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerSlotMappingTest {

    @Test
    void containerWindowPutsStorageThenHotbarAfterTheTopInventory() {
        assertEquals(54, PlayerSlotMapping.toWindowIndex(1, 54, 9));
        assertEquals(80, PlayerSlotMapping.toWindowIndex(1, 54, 35));
        assertEquals(81, PlayerSlotMapping.toWindowIndex(1, 54, 0));
        assertEquals(89, PlayerSlotMapping.toWindowIndex(1, 54, 8));
    }

    @Test
    void containerWindowHasNoArmorNorOffhand() {
        for (int slot = 36; slot <= 40; slot++) {
            assertEquals(-1, PlayerSlotMapping.toWindowIndex(1, 54, slot));
        }
        assertEquals(-1, PlayerSlotMapping.toWindowIndex(1, 54, -1));
        assertEquals(-1, PlayerSlotMapping.toWindowIndex(1, 54, 41));
    }

    @Test
    void playerWindowUsesItsOwnLayout() {
        assertEquals(36, PlayerSlotMapping.toWindowIndex(PlayerSlotMapping.PLAYER_WINDOW, 0, 0));
        assertEquals(44, PlayerSlotMapping.toWindowIndex(PlayerSlotMapping.PLAYER_WINDOW, 0, 8));
        assertEquals(9, PlayerSlotMapping.toWindowIndex(PlayerSlotMapping.PLAYER_WINDOW, 0, 9));
        assertEquals(35, PlayerSlotMapping.toWindowIndex(PlayerSlotMapping.PLAYER_WINDOW, 0, 35));
        assertEquals(8, PlayerSlotMapping.toWindowIndex(PlayerSlotMapping.PLAYER_WINDOW, 0, 36));
        assertEquals(5, PlayerSlotMapping.toWindowIndex(PlayerSlotMapping.PLAYER_WINDOW, 0, 39));
        assertEquals(45, PlayerSlotMapping.toWindowIndex(PlayerSlotMapping.PLAYER_WINDOW, 0, PlayerSlotMapping.OFFHAND_SLOT));
        assertEquals(-1, PlayerSlotMapping.toWindowIndex(PlayerSlotMapping.PLAYER_WINDOW, 0, 41));
    }

    @Test
    void windowIndexMapsBackToTheSamePlayerSlot() {
        for (int slot = 0; slot < PlayerSlotMapping.STORAGE_SIZE; slot++) {
            assertEquals(slot, PlayerSlotMapping.fromWindowIndex(27, PlayerSlotMapping.toWindowIndex(2, 27, slot)));
            assertEquals(slot, PlayerSlotMapping.fromWindowIndex(0, PlayerSlotMapping.toWindowIndex(PlayerSlotMapping.PLAYER_WINDOW, 0, slot)));
        }
        for (int slot = 36; slot <= PlayerSlotMapping.OFFHAND_SLOT; slot++) {
            assertEquals(slot, PlayerSlotMapping.fromWindowIndex(0, PlayerSlotMapping.toWindowIndex(PlayerSlotMapping.PLAYER_WINDOW, 0, slot)));
        }
    }

    @Test
    void indexesOutsideThePlayerInventoryMapToNothing() {
        for (int index = 0; index <= 4; index++) {
            assertEquals(-1, PlayerSlotMapping.fromWindowIndex(0, index));
        }
        assertEquals(-1, PlayerSlotMapping.fromWindowIndex(0, 46));
        assertEquals(-1, PlayerSlotMapping.fromWindowIndex(54, 10));
        assertEquals(-1, PlayerSlotMapping.fromWindowIndex(54, 53));
        assertEquals(-1, PlayerSlotMapping.fromWindowIndex(54, 90));
    }
}
