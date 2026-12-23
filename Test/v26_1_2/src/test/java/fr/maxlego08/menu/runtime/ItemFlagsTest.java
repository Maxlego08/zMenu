package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.menu.Menu;
import org.bukkit.inventory.ItemFlag;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The flags of an item, an unknown one included.
 */
public class ItemFlagsTest extends MenuRuntimeTestBase {

    @Test
    public void anUnknownFlagIsReportedAndTheOthersKept() throws IOException {
        while (server.getConsoleSender().nextMessage() != null) continue;
        Menu menu = this.load("unknown_flag", "size: 9\nname: \"Flags\"\nitems:\n  bundle:\n    slot: 0\n" + item("BUNDLE")
                + "      flags:\n        - HIDE_BUNDLE_CONTENTS\n        - HIDE_ADDITIONAL_TOOLTIP\n");
        StringBuilder console = new StringBuilder();
        for (String line = server.getConsoleSender().nextMessage(); line != null; line = server.getConsoleSender().nextMessage()) console.append(line).append('\n');

        assertTrue(console.toString().contains("Item flag HIDE_BUNDLE_CONTENTS is not valid"), console.toString());
        assertFalse(console.toString().contains("Item flag HIDE_ADDITIONAL_TOOLTIP"), console.toString());

        PlayerMock player = this.player();
        this.open(player, menu);
        assertTrue(top(player).getItem(0).getItemMeta().hasItemFlag(ItemFlag.HIDE_ADDITIONAL_TOOLTIP));
    }
}
