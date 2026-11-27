package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.event.PlayerOpenInventoryEvent;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.OpenCause;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.inventory.inventories.InventoryDefault;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Opening, pages, history (back, home, jump), open and close actions, open requirement, refresh.
 */
public class MenuNavigationTest extends MenuRuntimeTestBase {

    private Menu main;
    private Menu shop;

    @BeforeEach
    public void menus() throws IOException {
        this.shop = this.load("shop", "size: 18\nname: \"Shop\"\nitems:\n"
                + "  first:\n    slot: 0\n" + item("STONE")
                + "  second:\n    slot: 0\n    page: 2\n" + item("DIAMOND")
                + "  previous:\n    type: PREVIOUS\n    slot: 9\n    is-permanent: true\n" + item("ARROW")
                + "  next:\n    type: NEXT\n    slot: 17\n    is-permanent: true\n" + item("SPECTRAL_ARROW")
                + "  back:\n    type: BACK\n    slot: 10\n    is-permanent: true\n" + item("BARRIER")
                + "  home:\n    type: HOME\n    slot: 11\n    is-permanent: true\n" + item("OAK_DOOR")
                + "  jump:\n    type: JUMP\n    to-page: 2\n    slot: 12\n    is-permanent: true\n" + item("ENDER_PEARL"));
        this.main = this.load("main", "size: 9\nname: \"Main\"\nitems:\n"
                + "  go:\n    type: INVENTORY\n    inventory: runtime_shop\n    slot: 0\n" + item("CHEST"));
    }

    private static Material material(PlayerMock player, int slot) {
        ItemStack item = top(player).getItem(slot);
        return item == null ? null : item.getType();
    }

    @Test
    public void aMenuOpensWithItsTitleItsButtonsAndItsFillItem() throws IOException {
        Menu filled = this.load("filled", "size: 9\nname: \"Filled title\"\nfill-item:\n  material: GLASS_PANE\nitems:\n"
                + "  stone:\n    slot: 4\n" + item("STONE"));
        PlayerMock player = this.player();

        this.open(player, filled);

        InventoryDefault view = view(player);
        assertSame(filled, view.getMenuInventory());
        assertEquals("Filled title", PlainTextComponentSerializer.plainText().serialize(player.getOpenInventory().title()));
        assertEquals(9, top(player).getSize());
        assertEquals(Material.STONE, material(player, 4));
        assertEquals(Material.GLASS_PANE, material(player, 0));
        assertEquals(Material.GLASS_PANE, material(player, 8));
        assertEquals(1, view.getPage());
        assertEquals(1, view.getMaxPage());
    }

    @Test
    public void nextAndPreviousChangeThePageAndShowItsButtons() {
        PlayerMock player = this.player();
        this.open(player, this.shop);
        assertEquals(Material.STONE, material(player, 0));
        assertEquals(2, view(player).getMaxPage());

        this.click(player, 17);
        assertEquals(2, view(player).getPage());
        assertEquals(Material.DIAMOND, material(player, 0));
        assertEquals(2, this.manager.session(player).page());

        this.click(player, 9);
        assertEquals(1, view(player).getPage());
        assertEquals(Material.STONE, material(player, 0));
    }

    @Test
    public void openingAPageDirectlyShowsIt() {
        PlayerMock player = this.player();
        this.open(player, this.shop, 2);
        assertEquals(2, view(player).getPage());
        assertEquals(Material.DIAMOND, material(player, 0));
    }

    @Test
    public void anInventoryButtonPushesTheMenuAndBackPopsIt() {
        PlayerMock player = this.player();
        this.open(player, this.main);
        assertEquals(List.of(), history(player));

        this.click(player, 0);
        assertSame(this.shop, view(player).getMenuInventory());
        assertEquals(List.of(this.main), history(player));

        this.click(player, 10);
        assertSame(this.main, view(player).getMenuInventory());
        assertEquals(List.of(), history(player));
    }

    @Test
    public void nextAndPreviousKeepTheHistory() {
        PlayerMock player = this.player();
        this.open(player, this.main);
        this.click(player, 0);

        this.click(player, 17);
        assertEquals(2, view(player).getPage());
        assertEquals(List.of(this.main), history(player));

        this.click(player, 9);
        assertEquals(List.of(this.main), history(player));
    }

    @Test
    public void homeOpensTheFirstMenuAndClearsTheHistory() {
        PlayerMock player = this.player();
        this.open(player, this.main);
        this.click(player, 0);

        this.click(player, 11);
        assertSame(this.main, view(player).getMenuInventory());
        assertEquals(List.of(), history(player));
    }

    @Test
    public void jumpKeepsTheHistory() {
        PlayerMock player = this.player();
        this.open(player, this.main);
        this.click(player, 0);

        this.click(player, 12);
        assertEquals(2, view(player).getPage());
        assertEquals(List.of(this.main), history(player));
    }

    @Test
    public void jumpOpensItsPage() {
        PlayerMock player = this.player();
        this.open(player, this.shop);

        this.click(player, 12);
        assertSame(this.shop, view(player).getMenuInventory());
        assertEquals(2, view(player).getPage());
        assertEquals(Material.DIAMOND, material(player, 0));
    }

    @Test
    public void openActionsRunOnOpenAndCloseActionsWhenThePlayerLeaves() throws IOException {
        Menu menu = this.load("actions", "size: 9\nname: \"Actions\"\n"
                + "open-actions:\n  - type: message\n    messages: [\"runtime opened\"]\n"
                + "close-actions:\n  - type: message\n    messages: [\"runtime closed\"]\n"
                + "items: {}\n");
        PlayerMock player = this.player();

        this.open(player, menu);
        assertTrue(messages(player).stream().anyMatch(message -> message.contains("runtime opened")));

        this.leave(player);
        assertTrue(messages(player).stream().anyMatch(message -> message.contains("runtime closed")));
    }

    @Test
    public void closeActionsRunWhenThePlayerSwitchesToAnotherMenu() throws IOException {
        Menu menu = this.load("switch_actions", "size: 9\nname: \"Switch\"\n"
                + "close-actions:\n  - type: message\n    messages: [\"runtime switched\"]\n"
                + "items: {}\n");
        PlayerMock player = this.player();
        this.open(player, menu);
        messages(player);

        this.open(player, this.main);
        this.ticks(2L);

        assertSame(this.main, view(player).getMenuInventory());
        assertTrue(messages(player).stream().anyMatch(message -> message.contains("runtime switched")));
    }

    @Test
    public void anOpenRequirementThatFailsKeepsTheMenuClosedAndRunsItsDenyActions() throws IOException {
        Menu locked = this.load("locked", "size: 9\nname: \"Locked\"\n"
                + "open-requirement:\n  requirements:\n    - type: permission\n      permission: runtime.never\n"
                + "  deny:\n    - type: message\n      messages: [\"runtime denied\"]\n"
                + "items: {}\n");
        PlayerMock player = this.player();
        player.setOp(false);

        this.open(player, locked);

        assertFalse(holder(player) instanceof InventoryDefault, "the menu is not opened");
        assertTrue(messages(player).stream().anyMatch(message -> message.contains("runtime denied")));
    }

    @Test
    public void refreshingReopensTheSamePageWithTheSameHistory() {
        PlayerMock player = this.player();
        this.open(player, this.main);
        this.click(player, 0);
        this.click(player, 17);
        InventoryDefault before = view(player);

        this.manager.reopen(player);
        this.ticks(2L);

        InventoryDefault after = view(player);
        assertNotSame(before, after, "a refresh builds a new view");
        assertSame(this.shop, after.getMenuInventory());
        assertEquals(2, after.getPage());
        assertEquals(List.of(this.main), after.getHistory().menus());
        assertEquals(Material.DIAMOND, material(player, 0));
    }

    @Test
    public void theCurrentMenuIsTheOpenOne() {
        PlayerMock player = this.player();
        this.open(player, this.main);
        assertSame(this.main, this.manager.session(player).currentMenu().orElseThrow());

        this.click(player, 0);
        assertSame(this.shop, this.manager.session(player).currentMenu().orElseThrow());
    }

    @Test
    public void theCurrentMenuIsForgottenWhenThePlayerLeaves() {
        PlayerMock player = this.player();
        this.open(player, this.main);

        this.leave(player);

        assertTrue(this.manager.session(player).currentMenu().isEmpty());
    }

    @Test
    public void backReturnsToThePageThePlayerLeft() {
        PlayerMock player = this.player();
        this.open(player, this.shop);
        this.click(player, 17);
        assertEquals(2, view(player).getPage());

        this.manager.openFromCurrent(player, this.main, 1);
        this.ticks(2L);
        assertSame(this.main, view(player).getMenuInventory());
        assertEquals(List.of(this.shop), history(player));

        assertEquals(OpenResult.OPENED, this.manager.back(player));
        this.ticks(2L);
        assertSame(this.shop, view(player).getMenuInventory());
        assertEquals(2, view(player).getPage());
        assertEquals(List.of(), history(player));
    }

    @Test
    public void theHistoryIsDroppedWhenThePlayerLeavesTheMenus() {
        PlayerMock player = this.player();
        this.open(player, this.main);
        this.click(player, 0);
        assertEquals(List.of(this.main), history(player));

        this.leave(player);

        assertTrue(this.manager.session(player).history().isEmpty());
        assertEquals(OpenResult.FAILED, this.manager.back(player), "nothing to go back to");
    }

    @Test
    public void openingAMenuFromOutsideStartsAnEmptyHistory() {
        PlayerMock player = this.player();
        this.open(player, this.main);
        this.click(player, 0);

        this.open(player, this.main);

        assertEquals(List.of(), history(player));
    }

    @Test
    public void theHistoryOfTheViewIsTheOneOfTheSession() {
        PlayerMock player = this.player();
        this.open(player, this.main);
        this.click(player, 0);

        assertEquals(this.manager.session(player).history(), view(player).getHistory());
        assertSame(view(player), this.manager.session(player).currentView().orElseThrow());
        assertEquals(OpenCause.OPEN, view(player).getOpenCause());

        this.click(player, 17);
        assertEquals(OpenCause.PAGE, view(player).getOpenCause());
    }

    @Test
    public void aListenerCanChangeTheRequestOfTheOpenEvent() {
        PlayerMock player = this.player();
        Listener listener = new Listener() {
            @EventHandler
            public void onOpen(PlayerOpenInventoryEvent event) {
                if (event.getInventory() == MenuNavigationTest.this.main) event.setPage(1);
                if (event.getInventory() == MenuNavigationTest.this.shop) event.setRequest(event.getRequest().withPage(2));
            }
        };
        server.getPluginManager().registerEvents(listener, plugin);
        try {
            this.open(player, this.shop, 1);
            assertEquals(2, view(player).getPage());
        } finally {
            HandlerList.unregisterAll(listener);
        }
    }

    private List<Menu> history(PlayerMock player) {
        return this.manager.session(player).history().menus();
    }
}
