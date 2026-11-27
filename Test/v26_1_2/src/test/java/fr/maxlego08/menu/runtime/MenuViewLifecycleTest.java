package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.ViewState;
import fr.maxlego08.menu.registry.CoreRegistries;
import fr.maxlego08.menu.view.ContainerMenuView;
import fr.maxlego08.menu.view.ViewFactory;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The life of a view: its states, a close that runs once whatever closes it, and the factories creating views.
 */
public class MenuViewLifecycleTest extends MenuRuntimeTestBase {

    private Menu countingMenu(String name) throws IOException {
        return this.load(name, "size: 9\nname: \"" + name + "\"\n"
                + "close-actions:\n  - type: message\n    messages: [\"runtime " + name + " closed\"]\n"
                + "items: {}\n");
    }

    private static long closeMessages(PlayerMock player, String name) {
        return messages(player).stream().filter(message -> message.contains("runtime " + name + " closed")).count();
    }

    @Test
    public void aViewIsOpenWhileShownAndClosedOnceThePlayerLeaves() throws IOException {
        Menu menu = this.countingMenu("life_state");
        PlayerMock player = this.player();

        this.open(player, menu);
        MenuView view = view(player);
        assertEquals(ViewState.OPEN, view.state());
        assertFalse(view.isClosed());

        this.leave(player);
        assertEquals(ViewState.CLOSED, view.state());
        assertTrue(view.isClosed());
    }

    @Test
    public void closingAViewTwiceRunsItsCloseOnce() throws IOException {
        Menu menu = this.countingMenu("life_twice");
        PlayerMock player = this.player();
        this.open(player, menu);
        MenuView view = view(player);
        messages(player);

        assertTrue(view.close(CloseReason.CLOSED));
        assertFalse(view.close(CloseReason.CLOSED), "already closed");
        this.leave(player);

        assertEquals(1, closeMessages(player, "life_twice"));
    }

    @Test
    public void quittingClosesTheViewOnceAndForgetsTheSession() throws IOException {
        Menu menu = this.countingMenu("life_quit");
        PlayerMock player = this.player();
        this.open(player, menu);
        MenuView view = view(player);
        messages(player);

        player.disconnect();
        this.ticks(3L);

        assertTrue(view.isClosed());
        assertTrue(this.manager.findSession(player.getUniqueId()).isEmpty());
        assertEquals(1, closeMessages(player, "life_quit"), "the quit and the window closing do not both run the close");
    }

    @Test
    public void aSwitchClosesThePreviousViewAndKeepsTheSession() throws IOException {
        Menu first = this.countingMenu("life_first");
        Menu second = this.countingMenu("life_second");
        PlayerMock player = this.player();
        this.open(player, first);
        MenuView firstView = view(player);

        this.manager.openFromCurrent(player, second, 1);
        this.ticks(3L);

        assertTrue(firstView.isClosed());
        MenuView secondView = view(player);
        assertEquals(ViewState.OPEN, secondView.state());
        assertEquals(List.of(first), this.manager.session(player).history().menus());
    }

    @Test
    public void aRegisteredViewFactoryCreatesTheViews() throws IOException {
        Menu menu = this.load("life_factory", "size: 9\nname: \"Factory\"\nitems: {}\n");
        List<CountingView> created = new ArrayList<>();
        ViewFactory factory = new ViewFactory(ZMenuKeys.key("chest"), () -> {
            CountingView view = new CountingView();
            created.add(view);
            return view;
        });
        ViewFactory previous = plugin.getInventoryManager().getRegistries().writable(CoreRegistries.VIEW_FACTORY).replace(plugin, factory);
        try {
            PlayerMock player = this.player();
            this.open(player, menu);

            assertEquals(1, created.size());
            assertInstanceOf(CountingView.class, view(player));
            this.leave(player);
            assertEquals(List.of(CloseReason.CLOSED), created.getFirst().reasons);
        } finally {
            plugin.getInventoryManager().getRegistries().writable(CoreRegistries.VIEW_FACTORY).replace(plugin, previous);
        }
    }

    private static final class CountingView extends ContainerMenuView {

        private final List<CloseReason> reasons = new ArrayList<>();

        @Override
        protected void onClosed(@NotNull CloseReason reason) {
            this.reasons.add(reason);
            super.onClosed(reason);
        }
    }
}
