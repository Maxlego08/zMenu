package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.type.MenuType;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.requirement.actions.BackAction;
import fr.maxlego08.menu.requirement.actions.CloseAction;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Actions and requirements run in a {@link MenuContext}: what it holds on open, close and click, and without a view.
 */
public class MenuContextTest extends MenuRuntimeTestBase {

    private static final class Capture extends Action {

        private final List<MenuContext> contexts = new ArrayList<>();

        private Capture() {
            this.setChance(100);
        }

        @Override
        protected void execute(@NotNull MenuContext context) {
            this.contexts.add(context);
        }
    }

    private MenuType chest() {
        return plugin.getInventoryManager().getRegistries().registry(Registries.MENU_TYPE).get(ZMenuKeys.key("chest")).orElseThrow();
    }

    @Test
    public void openAndCloseActionsGetTheViewTheMenuAndTheirTrigger() {
        Capture open = new Capture();
        Capture close = new Capture();
        ContainerMenu menu = this.manager.newContainerMenu(this.chest(), plugin, "context_lifecycle")
                .size(9).openActions(List.of(open)).closeActions(List.of(close)).build();
        PlayerMock player = this.player();

        this.open(player, menu);
        MenuView view = view(player);
        this.leave(player);

        MenuContext opened = open.contexts.getFirst();
        assertEquals(MenuTrigger.OPEN, opened.trigger());
        assertSame(player, opened.player());
        assertSame(menu, opened.menu());
        assertSame(view, opened.view().orElseThrow());
        assertEquals(MenuTrigger.CLOSE, close.contexts.getFirst().trigger());
        assertSame(view, close.contexts.getFirst().view().orElseThrow());
    }

    @Test
    public void aClickGivesTheButtonAndTheHistory() throws IOException {
        Menu first = this.load("context_first", "size: 9\nname: \"First\"\nitems: {}\n");
        Menu menu = this.load("context_click", "size: 9\nname: \"Click\"\nitems:\n  a:\n    slot: 0\n" + item("STONE"));
        Button button = ((ContainerMenu) menu).getButtons().iterator().next();
        Capture click = new Capture();
        button.setActions(List.of(click));
        PlayerMock player = this.player();
        this.open(player, first);
        this.manager.openFromCurrent(player, menu, 1);
        this.ticks(2L);

        this.click(player, 0);

        MenuContext clicked = click.contexts.getFirst();
        assertEquals(MenuTrigger.CLICK, clicked.trigger());
        assertSame(button, clicked.button());
        assertEquals(List.of(first), clicked.history().menus());
        assertTrue(clicked.view().isPresent());
    }

    @Test
    public void aContextOutsideAViewHasNoViewAndTheHistory() throws IOException {
        Menu first = this.load("context_outside_first", "size: 9\nname: \"First\"\nitems: {}\n");
        Menu second = this.load("context_outside_second", "size: 9\nname: \"Second\"\nitems: {}\n");
        PlayerMock player = this.player();
        this.open(player, first);
        this.manager.openFromCurrent(player, second, 1);
        this.ticks(2L);

        MenuContext context = this.manager.context(player, null, new Placeholders(), MenuTrigger.COMMAND);

        assertFalse(context.view().isPresent());
        assertNull(context.menu());
        assertEquals(List.of(first), context.history().menus());
        assertEquals(MenuTrigger.COMMAND, context.trigger());
    }

    @Test
    public void closeAndBackWorkWithoutAView() throws IOException {
        Menu first = this.load("context_back_first", "size: 9\nname: \"First\"\nitems: {}\n");
        Menu second = this.load("context_back_second", "size: 9\nname: \"Second\"\nitems: {}\n");
        PlayerMock player = this.player();
        this.open(player, first);
        this.manager.openFromCurrent(player, second, 1);
        this.ticks(2L);

        BackAction back = new BackAction(this.manager);
        back.setChance(100);
        back.preExecute(this.manager.context(player, null, new Placeholders(), MenuTrigger.DIALOG));
        this.ticks(2L);
        assertSame(first, view(player).getMenuInventory(), "back without a view, as from a dialog");

        CloseAction close = new CloseAction();
        close.setChance(100);
        close.preExecute(this.manager.context(player, null, new Placeholders(), MenuTrigger.DIALOG));
        this.ticks(3L);
        assertFalse(holder(player) instanceof MenuView, "close without a view closes the inventory");
    }

    @Test
    public void withPlayerAndWithButtonKeepTheRest() {
        PlayerMock first = this.player();
        PlayerMock second = this.player();
        MenuContext context = this.manager.context(first, null, new Placeholders(), MenuTrigger.OTHER);

        MenuContext other = context.withPlayer(second);

        assertSame(second, other.player());
        assertSame(context.placeholders(), other.placeholders());
        assertEquals(MenuTrigger.OTHER, other.trigger());
        assertSame(first, context.player(), "a context is immutable");
    }
}
