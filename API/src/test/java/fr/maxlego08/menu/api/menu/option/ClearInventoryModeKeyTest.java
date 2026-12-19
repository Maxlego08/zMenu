package fr.maxlego08.menu.api.menu.option;

import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClearInventoryModeKeyTest {

    @Test
    void dashAndCaseAreNormalised() {
        assertEquals(ClearInventoryMode.parseKey("packet_event"), ClearInventoryMode.parseKey("Packet-Event"));
        assertEquals(Key.key("my-plugin", "some_mode"), ClearInventoryMode.parseKey("my-plugin:some-mode"));
    }
}
