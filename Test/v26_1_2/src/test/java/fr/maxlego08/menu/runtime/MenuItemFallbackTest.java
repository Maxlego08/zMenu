package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.menu.Menu;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A menu with an item that cannot be shown still opens, with its other items.
 */
public class MenuItemFallbackTest extends MenuRuntimeTestBase {

    @Test
    public void aBlockWithoutAnItemFormShowsStone() throws IOException {
        Menu menu = this.load("no_item_form", "size: 9\nname: \"Portal\"\nitems:\n  portal:\n    slot: 0\n" + item("NETHER_PORTAL")
                + "  diamond:\n    slot: 1\n" + item("DIAMOND"));
        PlayerMock player = this.player();

        this.open(player, menu);

        view(player);
        assertEquals(Material.STONE, top(player).getItem(0).getType());
        assertEquals(Material.DIAMOND, top(player).getItem(1).getType());
    }
}
