package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.SlotRef;
import fr.maxlego08.menu.api.menu.view.ViewState;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Slots of a view: a slot of the menu and the same number in the player inventory are two slots, a refresh writes
 * where the button is, and a click is always handled by zMenu.
 */
public class MenuSlotTest extends MenuRuntimeTestBase {

    @Test
    public void aRefreshedPlayerInventoryButtonStaysInThePlayerInventory() throws IOException {
        Menu menu = this.load("slot_refresh", "size: 9\nname: \"Refresh\"\nupdate-interval: 50\nclear-inventory: true\n"
                + "items:\n  hand:\n    slot: 2\n    update: true\n    item:\n      material: GOLD_INGOT\n      name: \"<gold>Gold\"\n");
        Button button = ((ContainerMenu) menu).getButtons().iterator().next();
        button.setPlayerInventory(true);
        PlayerMock player = this.player();

        this.open(player, menu);
        this.ticks(20L);

        assertEquals(Material.GOLD_INGOT, player.getInventory().getItem(2).getType());
        assertNull(top(player).getItem(2), "the refresh never writes the menu slot of the same number");
    }

    @Test
    public void cancellingAPlayerSlotKeepsTheMenuSlotOfTheSameNumber() throws IOException {
        Menu menu = this.load("slot_cancel", "size: 9\nname: \"Cancel\"\nitems:\n  stone:\n    slot: 2\n" + item("STONE"));
        PlayerMock player = this.player();
        this.open(player, menu);
        MenuView view = view(player);

        assertDoesNotThrow(() -> view.cancel(SlotRef.player(2)));
        assertDoesNotThrow(() -> view.cancel(SlotRef.menu(2)));
        assertEquals(Material.STONE, top(player).getItem(2).getType());
        assertEquals(ViewState.OPEN, view.state());
    }

    @Test
    public void aDoubleClickIsCancelled() throws IOException {
        Menu menu = this.load("slot_double", "size: 9\nname: \"Double\"\nitems:\n  stone:\n    slot: 0\n" + item("STONE"));
        PlayerMock player = this.player();
        this.open(player, menu);

        InventoryClickEvent event = player.simulateInventoryClick(player.getOpenInventory(), ClickType.DOUBLE_CLICK, 0);

        assertTrue(event.isCancelled(), "a double click on a button no longer goes through to the window");
    }

    @Test
    public void aMenuStillOpensAfterItsViewWasClosedTwice() throws IOException {
        Menu menu = this.load("slot_reopen", "size: 9\nname: \"Reopen\"\nitems:\n  stone:\n    slot: 0\n" + item("STONE"));
        PlayerMock player = this.player();
        this.open(player, menu);
        MenuView first = view(player);
        this.leave(player);
        first.close(fr.maxlego08.menu.api.menu.view.CloseReason.CLOSED);

        this.open(player, menu);

        assertEquals(Material.STONE, top(player).getItem(0).getType());
    }
}
