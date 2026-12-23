package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.ViewState;
import fr.maxlego08.menu.view.BaseMenuView;
import fr.maxlego08.menu.view.MenuViewListener;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.concurrent.locks.LockSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code prevent-close}: a menu shown again when its player closes it, and closed by everything else.
 */
public class PreventCloseTest extends MenuRuntimeTestBase {

    private Menu menu(String name, String extra) throws IOException {
        return this.load(name, "size: 9\nname: \"" + name + "\"\nprevent-close: true\n" + extra
                + "open-actions:\n  - type: message\n    messages: [\"" + name + " opened\"]\n"
                + "close-actions:\n  - type: message\n    messages: [\"" + name + " closed\"]\n"
                + "items:\n  quit:\n    slot: 0\n" + item("BARRIER") + "    actions:\n      - type: close\n");
    }

    private Menu withPlayerButton(String name, String extra) throws IOException {
        Menu menu = this.load(name, "size: 9\nname: \"" + name + "\"\nprevent-close: true\n" + extra
                + "items:\n  hand:\n    slot: 4\n" + item("GOLD_INGOT"));
        for (Button button : ((ContainerMenu) menu).getButtons()) button.setPlayerInventory(true);
        return menu;
    }

    /**
     * What the server does when the client closes the window, with Escape or the inventory key.
     */
    private static void escape(PlayerMock player) {
        player.closeInventory(InventoryCloseEvent.Reason.PLAYER);
    }

    private static int count(PlayerMock player, Material material) {
        int total = 0;
        for (ItemStack itemStack : player.getInventory().getContents()) {
            if (itemStack != null && itemStack.getType() == material) total += itemStack.getAmount();
        }
        return total;
    }

    private static Material at(PlayerMock player, int slot) {
        ItemStack itemStack = player.getInventory().getItem(slot);
        return itemStack == null ? null : itemStack.getType();
    }

    private String console() {
        StringBuilder console = new StringBuilder();
        for (String line = server.getConsoleSender().nextMessage(); line != null; line = server.getConsoleSender().nextMessage()) console.append(line).append('\n');
        return console.toString();
    }

    @Test
    public void escapeShowsTheSameViewAgainWithoutOpenOrCloseActions() throws IOException {
        Menu menu = this.menu("prevent_same", "");
        PlayerMock player = this.player();
        this.open(player, menu);
        MenuView view = view(player);
        view.getInventory().setItem(5, new ItemStack(Material.DIAMOND, 3));
        messages(player);

        for (int close = 0; close < 3; close++) {
            escape(player);
            assertNull(holder(player), "the client closes the window first");
            this.ticks(2L);
            assertSame(view, view(player));
        }

        assertEquals(ViewState.OPEN, view.state());
        assertEquals(new ItemStack(Material.DIAMOND, 3), top(player).getItem(5));
        assertSame(view, this.manager.session(player).currentView().orElseThrow());
        assertTrue(messages(player).isEmpty());
    }

    @Test
    public void withoutTheOptionEscapeCloses() throws IOException {
        PlayerMock player = this.player();
        this.open(player, this.load("prevent_off", "size: 9\nname: \"Off\"\nitems: {}\n"));
        MenuView view = view(player);
        escape(player);
        this.ticks(2L);
        assertTrue(view.isClosed());
        assertNull(holder(player));
    }

    @Test
    public void aCloseButtonAndAnotherPluginStillClose() throws IOException {
        Menu menu = this.menu("prevent_button", "");
        PlayerMock player = this.player();
        this.open(player, menu);
        MenuView view = view(player);
        messages(player);
        this.click(player, 0);
        assertTrue(view.isClosed());
        assertNull(holder(player));
        assertEquals(1, messages(player).size(), "the close actions run once");

        this.open(player, menu);
        view = view(player);
        player.closeInventory();
        this.ticks(2L);
        assertTrue(view.isClosed());
        assertNull(holder(player));
    }

    @Test
    public void anotherMenuReplacesIt() throws IOException {
        Menu menu = this.menu("prevent_switch", "");
        Menu other = this.load("prevent_switch_other", "size: 9\nname: \"Other\"\nitems: {}\n");
        PlayerMock player = this.player();
        this.open(player, menu);
        MenuView view = view(player);
        this.manager.openFromCurrent(player, other, 1);
        this.ticks(2L);
        assertTrue(view.isClosed());
        assertSame(other, view(player).getMenuInventory());

        escape(player);
        this.ticks(2L);
        assertNull(holder(player), "the other menu has its own setting");
    }

    @Test
    public void aMenuOpenedDuringTheTickReplacesIt() throws IOException {
        Menu menu = this.menu("prevent_gap", "");
        Menu other = this.load("prevent_gap_other", "size: 9\nname: \"Other\"\nitems: {}\n");
        PlayerMock player = this.player();
        this.open(player, menu);
        MenuView view = view(player);
        escape(player);
        this.manager.open(player, other, 1);
        this.ticks(3L);
        assertTrue(view.isClosed());
        assertSame(other, view(player).getMenuInventory());
    }

    @Test
    public void aContainerOpenedDuringTheTickIsLeftOpen() throws IOException {
        PlayerMock player = this.player();
        this.open(player, this.menu("prevent_chest", ""));
        MenuView view = view(player);
        escape(player);
        var chest = server.createInventory(null, 27);
        player.openInventory(chest);
        this.ticks(2L);
        assertTrue(view.isClosed());
        assertSame(chest, top(player));
    }

    @Test
    public void anAsynchronousMenuBeingBuiltIsShownAfterwards() throws IOException {
        Menu menu = this.menu("prevent_async", "clear-inventory: true\n");
        Menu async = this.load("prevent_async_other", "size: 9\nname: \"Async\"\nitems:\n  stone:\n    slot: 4\n    open-async: true\n" + item("STONE"));
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItem(3, new ItemStack(Material.DIAMOND, 5));
        this.open(player, menu);
        MenuView view = view(player);

        this.manager.openFromCurrent(player, async, 1);
        MenuView building = this.manager.session(player).currentView().orElseThrow();
        assertNotSame(view, building);
        escape(player);
        long deadline = System.currentTimeMillis() + 2000L;
        while (building.state() == ViewState.OPENING && System.currentTimeMillis() < deadline) {
            this.ticks(1L);
            LockSupport.parkNanos(5_000_000L);
        }
        this.ticks(3L);

        assertTrue(view.isClosed());
        assertSame(building, view(player));
        assertEquals(5, count(player, Material.DIAMOND));
    }

    @Test
    public void thePermissionLetsAPlayerClose() throws IOException {
        PlayerMock player = this.player();
        player.addAttachment(plugin, MenuViewListener.BYPASS_PREVENT_CLOSE_PERMISSION, true);
        this.open(player, this.menu("prevent_bypass", ""));
        MenuView view = view(player);
        escape(player);
        this.ticks(2L);
        assertTrue(view.isClosed());
        assertNull(holder(player));
    }

    @Test
    public void aWindowClosedOverAndOverStaysClosed() throws IOException {
        PlayerMock player = this.player();
        this.open(player, this.menu("prevent_loop", ""));
        MenuView view = view(player);
        for (int close = 0; close < 10; close++) {
            escape(player);
            this.ticks(2L);
            assertSame(view, view(player), "close " + close);
        }
        escape(player);
        this.ticks(2L);
        assertTrue(view.isClosed());
        assertNull(holder(player));
    }

    @Test
    public void anOpeningCancelledByAnotherPluginClosesItAndGivesTheInventoryBack() throws IOException {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItem(3, new ItemStack(Material.DIAMOND, 5));
        this.open(player, this.menu("prevent_cancelled", "clear-inventory: true\n"));
        MenuView view = view(player);
        Listener listener = new Listener() {
            @EventHandler
            public void onOpen(InventoryOpenEvent event) {
                event.setCancelled(true);
            }
        };
        server.getPluginManager().registerEvents(listener, plugin);
        try {
            escape(player);
            this.ticks(2L);
        } finally {
            HandlerList.unregisterAll(listener);
        }
        assertTrue(view.isClosed());
        assertEquals(new ItemStack(Material.DIAMOND, 5), player.getInventory().getItem(3));
        assertTrue(plugin.getClearedInventoryService().state(player).isEmpty());
    }

    @Test
    public void aClearedInventoryStaysClearedAndComesBackOnce() throws IOException {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItem(3, new ItemStack(Material.DIAMOND, 5));
        this.open(player, this.withPlayerButton("prevent_cleared", "clear-inventory: true\n"));
        assertEquals(Material.GOLD_INGOT, at(player, 4));

        escape(player);
        assertEquals(0, count(player, Material.GOLD_INGOT), "no menu item is usable while no window is open");
        assertEquals(0, count(player, Material.DIAMOND));
        this.ticks(2L);
        assertEquals(Material.GOLD_INGOT, at(player, 4), "the button is back");
        assertEquals(0, count(player, Material.DIAMOND));
        assertTrue(plugin.getClearedInventoryService().state(player).isPresent());

        player.closeInventory();
        this.ticks(2L);
        assertEquals(0, count(player, Material.GOLD_INGOT));
        assertEquals(new ItemStack(Material.DIAMOND, 5), player.getInventory().getItem(3));
        assertEquals(5, count(player, Material.DIAMOND));
    }

    @Test
    public void aRealItemUnderAButtonIsNeverLost() throws IOException {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItem(4, new ItemStack(Material.DIAMOND, 5));
        this.open(player, this.withPlayerButton("prevent_stash", ""));
        assertEquals(Material.GOLD_INGOT, at(player, 4));

        escape(player);
        player.getInventory().setItem(4, new ItemStack(Material.EMERALD, 2));
        this.ticks(2L);
        assertEquals(Material.GOLD_INGOT, at(player, 4));

        player.closeInventory();
        this.ticks(2L);
        assertEquals(5, count(player, Material.DIAMOND));
        assertEquals(2, count(player, Material.EMERALD), "got while no window was open");
        assertEquals(0, count(player, Material.GOLD_INGOT));
    }

    @Test
    public void nothingIsPickedUpDuringTheTick() throws IOException {
        PlayerMock player = this.player();
        this.open(player, this.menu("prevent_pickup", "cancel-item-pickup: true\n"));
        escape(player);
        Item item = player.getWorld().dropItem(player.getLocation(), new ItemStack(Material.DIRT));
        EntityPickupItemEvent event = new EntityPickupItemEvent(player, item, 0);
        event.callEvent();
        assertTrue(event.isCancelled());
        this.ticks(2L);
    }

    @Test
    public void quittingDuringTheTickClosesOnce() throws IOException {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItem(3, new ItemStack(Material.DIAMOND, 5));
        this.open(player, this.menu("prevent_quit", "clear-inventory: true\n"));
        MenuView view = view(player);
        messages(player);
        escape(player);
        player.disconnect();
        this.ticks(3L);
        assertTrue(view.isClosed());
        assertEquals(1, messages(player).stream().filter(message -> message.contains("prevent_quit closed")).count());
        assertEquals(5, count(player, Material.DIAMOND));
    }

    @Test
    public void dyingDuringTheTickDoesNotShowItAgain() throws IOException {
        PlayerMock player = this.player();
        this.open(player, this.menu("prevent_death", ""));
        MenuView view = view(player);
        escape(player);
        player.setHealth(0);
        this.ticks(2L);
        assertTrue(view.isClosed());
        assertFalse(holder(player) instanceof MenuView);
    }

    @Test
    public void aMenuToldToCloseIsNotShownAgain() throws IOException {
        Menu menu = this.menu("prevent_told", "");
        PlayerMock player = this.player();
        this.open(player, menu);
        MenuView view = view(player);
        escape(player);
        view.closeWithAnimation(player::closeInventory);
        this.ticks(2L);
        assertTrue(view.isClosed(), "a delayed close action during the tick");
        assertNull(holder(player));

        this.open(player, menu);
        view = view(player);
        view.closeWithAnimation(() -> {
        });
        escape(player);
        this.ticks(2L);
        assertTrue(view.isClosed(), "Escape during the close animation");

        this.open(player, menu);
        view = view(player);
        escape(player);
        plugin.getMenuViewListener().close();
        this.ticks(2L);
        assertTrue(view.isClosed(), "every menu closed by a reload during the tick");
    }

    @Test
    public void theLocationItWasOpenedFromIsKept() throws IOException {
        PlayerMock player = this.player();
        this.open(player, this.menu("prevent_location", ""));
        Location opened = ((BaseMenuView) view(player)).getOpenLocation().clone();
        player.setLocation(opened.clone().add(1, 0, 0));
        escape(player);
        this.ticks(2L);
        assertEquals(opened, ((BaseMenuView) view(player)).getOpenLocation(), "close-on-move still counts from there");
    }

    @Test
    public void theOptionIsWrittenBackAndCopied() throws IOException {
        ContainerMenu menu = (ContainerMenu) this.menu("prevent_written", "");
        YamlConfiguration written = new YamlConfiguration();
        menu.serialize(written);
        assertTrue(written.getBoolean("prevent-close"));
        assertTrue(menu.toBuilder().build().isPreventClose());

        ContainerMenu without = (ContainerMenu) this.load("prevent_unwritten", "size: 9\nname: \"Off\"\nitems: {}\n");
        YamlConfiguration other = new YamlConfiguration();
        without.serialize(other);
        assertFalse(other.contains("prevent-close"));
    }

    @Test
    public void aMenuNothingClosesIsReported() throws IOException {
        String button = "size: 9\nname: \"Exit\"\nprevent-close: %s\nitems:\n  a:\n    slot: 0\n" + item("STONE");
        String warning = "nothing in the menu closes it";
        this.console();

        this.load("exit_none", button.formatted(true) + "    actions:\n      - type: message\n        messages: [\"hi\"]\n");
        assertTrue(this.console().contains(warning));
        this.load("exit_off", button.formatted(false));
        assertFalse(this.console().contains(warning));
        this.load("exit_close", button.formatted(true) + "    actions:\n      - type: close\n");
        this.load("exit_option", button.formatted(true) + "    close-inventory: true\n");
        this.load("exit_command", button.formatted(true) + "    actions:\n      - type: player-command\n        commands: [\"spawn\"]\n");
        this.load("exit_requirement", button.formatted(true) + "    click-requirement:\n      a:\n        clicks: [LEFT]\n        requirements:\n"
                + "          - type: permission\n            permission: \"a\"\n            deny:\n              - type: close\n");
        this.load("exit_else", button.formatted(true) + "    view-requirement:\n      requirements:\n        - type: permission\n          permission: \"a\"\n"
                + "    else:\n      slot: 0\n      item:\n        material: DIRT\n      actions:\n        - type: back\n");
        assertFalse(this.console().contains(warning));
    }
}
