package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.view.BaseMenuView;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code clear-inventory}: the player's items are stored while a menu is open and given back when they leave,
 * buttons shown in the player inventory, items the player gets while the menu is open.
 */
public class MenuPlayerInventoryTest extends MenuRuntimeTestBase {

    private Menu clearing(String name) throws IOException {
        return this.load(name, "size: 9\nname: \"" + name + "\"\nclear-inventory: true\n"
                + "close-actions:\n  - type: message\n    messages: [\"runtime " + name + " closed\"]\n"
                + "items:\n  stone:\n    slot: 0\n" + item("STONE"));
    }

    private static int count(PlayerInventory inventory, Material material) {
        return Arrays.stream(inventory.getStorageContents()).filter(Objects::nonNull).filter(item -> item.getType() == material).mapToInt(ItemStack::getAmount).sum();
    }

    private PlayerMock playerWithDirt() {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItem(3, new ItemStack(Material.DIRT, 12));
        return player;
    }

    @Test
    public void theInventoryIsStoredWhileTheMenuIsOpenAndGivenBackWhenThePlayerLeaves() throws IOException {
        Menu menu = this.clearing("clear_a");
        PlayerMock player = this.playerWithDirt();

        this.open(player, menu);
        assertEquals(0, count(player.getInventory(), Material.DIRT));

        this.leave(player);
        assertEquals(12, count(player.getInventory(), Material.DIRT));
        assertEquals(Material.DIRT, player.getInventory().getItem(3).getType(), "the item is back in its slot");
    }

    @Test
    public void switchingBetweenTwoClearingMenusGivesTheInventoryBackOnce() throws IOException {
        Menu first = this.clearing("clear_b");
        Menu second = this.clearing("clear_c");
        PlayerMock player = this.playerWithDirt();

        this.open(player, first);
        this.open(player, second);
        this.ticks(3L);
        assertSame(second, view(player).getMenuInventory());
        assertEquals(0, count(player.getInventory(), Material.DIRT));

        this.leave(player);
        assertEquals(12, count(player.getInventory(), Material.DIRT));
    }

    @Test
    public void switchingFromAClearingMenuToANormalOneGivesTheInventoryBack() throws IOException {
        Menu first = this.clearing("clear_d");
        Menu normal = this.load("normal", "size: 9\nname: \"Normal\"\nitems: {}\n");
        PlayerMock player = this.playerWithDirt();

        this.open(player, first);
        this.open(player, normal);
        this.ticks(3L);

        assertSame(normal, view(player).getMenuInventory());
        assertEquals(12, count(player.getInventory(), Material.DIRT));

        this.leave(player);
        assertEquals(12, count(player.getInventory(), Material.DIRT));
    }

    @Test
    public void aPlayerInventoryButtonIsShownInThePlayerInventoryAndRemovedWhenThePlayerLeaves() throws IOException {
        Menu menu = this.load("player_button", "size: 9\nname: \"Player button\"\nclear-inventory: true\n"
                + "items:\n  hand:\n    slot: 0\n" + item("GOLD_INGOT"));
        Button button = ((ContainerMenu) menu).getButtons().iterator().next();
        button.setPlayerInventory(true);
        PlayerMock player = this.playerWithDirt();

        this.open(player, menu);
        assertEquals(Material.GOLD_INGOT, player.getInventory().getItem(0).getType());
        assertNull(top(player).getItem(0), "not in the menu");

        this.leave(player);
        assertEquals(0, count(player.getInventory(), Material.GOLD_INGOT));
        assertEquals(12, count(player.getInventory(), Material.DIRT));
    }

    @Test
    public void theMenuLeftNoLongerWritesOverTheButtonsOfTheNextOne() throws IOException {
        Menu first = this.load("player_button_old", "size: 9\nname: \"Old\"\nclear-inventory: true\n"
                + "items:\n  hand:\n    slot: 0\n" + item("GOLD_INGOT"));
        Menu second = this.load("player_button_new", "size: 9\nname: \"New\"\nclear-inventory: true\n"
                + "items:\n  hand:\n    slot: 0\n" + item("DIAMOND"));
        ((ContainerMenu) first).getButtons().iterator().next().setPlayerInventory(true);
        ((ContainerMenu) second).getButtons().iterator().next().setPlayerInventory(true);
        PlayerMock player = this.playerWithDirt();

        this.open(player, first);
        BaseMenuView old = (BaseMenuView) view(player);
        this.manager.open(player, second, 1);
        this.ticks(1L);
        assertSame(second, view(player).getMenuInventory());
        assertTrue(!old.isClosed(), "the old view closes a tick after the player left it");
        old.updateItem(true, 0, new ItemStack(Material.GOLD_INGOT), true);
        this.ticks(3L);

        assertSame(second, view(player).getMenuInventory());
        assertEquals(Material.DIAMOND, player.getInventory().getItem(0).getType());
        assertEquals(0, count(player.getInventory(), Material.GOLD_INGOT));
    }

    @Test
    public void aPlayerInventoryButtonOfTheSecondPageIsShownInItsSlotOnThatPageOnly() throws IOException {
        Menu menu = this.load("player_button_page", "size: 54\nname: \"Player button page\"\nclear-inventory: true\n"
                + "items:\n  hand:\n    slot: 5\n    page: 2\n" + item("GOLD_INGOT"));
        Button button = ((ContainerMenu) menu).getButtons().iterator().next();
        button.setPlayerInventory(true);
        PlayerMock player = this.playerWithDirt();

        this.open(player, menu, 1);
        assertEquals(0, count(player.getInventory(), Material.GOLD_INGOT), "not on the first page");

        this.open(player, menu, 2);
        this.ticks(3L);
        assertEquals(2, view(player).getPage());
        assertEquals(Material.GOLD_INGOT, player.getInventory().getItem(5).getType(), "in the slot written in the file");
        assertEquals(1, count(player.getInventory(), Material.GOLD_INGOT));

        this.leave(player);
        assertEquals(0, count(player.getInventory(), Material.GOLD_INGOT));
    }

    @Test
    public void anItemTheplayerGetsWhileTheMenuIsOpenIsKept() throws IOException {
        Menu menu = this.clearing("clear_e");
        PlayerMock player = this.playerWithDirt();

        this.open(player, menu);
        player.getInventory().setItem(8, new ItemStack(Material.EMERALD, 2));

        this.leave(player);
        assertEquals(2, count(player.getInventory(), Material.EMERALD));
        assertEquals(12, count(player.getInventory(), Material.DIRT));
    }

    @Test
    public void dyingRunsTheCloseActions() throws IOException {
        Menu menu = this.clearing("clear_f");
        PlayerMock player = this.playerWithDirt();
        this.open(player, menu);
        MenuView view = view(player);
        messages(player);

        player.setHealth(0);
        this.ticks(3L);

        assertTrue(view.isClosed(), "the death closed the view");
        List<String> messages = messages(player);
        assertTrue(messages.stream().anyMatch(message -> message.contains("runtime clear_f closed")), messages.toString());
    }
}
