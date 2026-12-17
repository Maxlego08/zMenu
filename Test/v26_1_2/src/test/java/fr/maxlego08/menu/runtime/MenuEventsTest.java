package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.event.MenuCloseEvent;
import fr.maxlego08.menu.api.event.MenuOpenedEvent;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.MenuView;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The Bukkit events and the {@link MenuListener} of a view: opened once shown, closed once with its reason.
 */
public class MenuEventsTest extends MenuRuntimeTestBase {

    private final List<MenuView> opened = new ArrayList<>();
    private final List<CloseReason> closed = new ArrayList<>();
    private final List<CloseReason> listenerClosed = new ArrayList<>();
    private final List<MenuView[]> switches = new ArrayList<>();

    private final Listener events = new Listener() {
        @EventHandler
        public void onOpened(MenuOpenedEvent event) {
            MenuEventsTest.this.opened.add(event.getView());
        }

        @EventHandler
        public void onClose(MenuCloseEvent event) {
            MenuEventsTest.this.closed.add(event.getReason());
        }
    };

    private final MenuListener listener = new MenuListener() {
        @Override
        public void onClose(@NotNull MenuView view, @NotNull CloseReason reason) {
            MenuEventsTest.this.listenerClosed.add(reason);
        }

        @Override
        public void onSwitch(@NotNull MenuView from, @NotNull MenuView to) {
            MenuEventsTest.this.switches.add(new MenuView[]{from, to});
        }
    };

    @BeforeEach
    public void register() {
        server.getPluginManager().registerEvents(this.events, plugin);
        this.manager.registerInventoryListener(this.listener);
    }

    @AfterEach
    public void unregister() {
        HandlerList.unregisterAll(this.events);
        this.manager.unregisterInventoryListener(this.listener);
    }

    private Menu menu(String name) throws IOException {
        return this.load(name, "size: 9\nname: \"" + name + "\"\nitems:\n  stone:\n    slot: 0\n" + item("STONE"));
    }

    @Test
    public void openingAMenuFiresOpenedOnceWithItsView() throws IOException {
        PlayerMock player = this.player();
        this.open(player, this.menu("events_open"));

        assertEquals(1, this.opened.size());
        assertSame(view(player), this.opened.getFirst());
    }

    @Test
    public void leavingTheMenusClosesTheViewOnce() throws IOException {
        PlayerMock player = this.player();
        this.open(player, this.menu("events_leave"));
        MenuView view = view(player);

        this.leave(player);
        view.close(CloseReason.CLOSED);

        assertEquals(List.of(CloseReason.CLOSED), this.closed);
        assertEquals(List.of(CloseReason.CLOSED), this.listenerClosed);
    }

    @Test
    public void anotherMenuSwitchesAndClosesTheOldView() throws IOException {
        PlayerMock player = this.player();
        this.open(player, this.menu("events_first"));
        MenuView first = view(player);

        this.open(player, this.menu("events_second"));
        this.ticks(2L);

        assertEquals(1, this.switches.size());
        assertSame(first, this.switches.getFirst()[0]);
        assertSame(view(player), this.switches.getFirst()[1]);
        assertEquals(List.of(CloseReason.SWITCH), this.closed);
    }
}
