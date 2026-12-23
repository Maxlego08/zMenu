package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.view.MenuView;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An empty {@code main-menu} means the server has no main menu; a name no menu has is still reported.
 */
public class EmptyMainMenuTest extends MenuRuntimeTestBase {

    private static final String NO_MAIN_MENU = "This server has no main menu.";

    private String mainMenu;
    private boolean swapKey;

    @BeforeEach
    public void emptyMainMenu() {
        this.mainMenu = Configuration.mainMenu;
        this.swapKey = Configuration.useSwapItemOffHandKeyToOpenMainMenu;
        Configuration.mainMenu = "";
    }

    @AfterEach
    public void restore() {
        Configuration.mainMenu = this.mainMenu;
        Configuration.useSwapItemOffHandKeyToOpenMainMenu = this.swapKey;
    }

    private String consoleAfterLoading() {
        while (server.getConsoleSender().nextMessage() != null) continue;
        this.manager.loadInventories();
        StringBuilder console = new StringBuilder();
        for (String line = server.getConsoleSender().nextMessage(); line != null; line = server.getConsoleSender().nextMessage()) console.append(line).append('\n');
        return console.toString();
    }

    private static PlayerSwapHandItemsEvent swap(PlayerMock player) {
        PlayerSwapHandItemsEvent event = new PlayerSwapHandItemsEvent(player, ItemStack.empty(), ItemStack.empty());
        server.getPluginManager().callEvent(event);
        return event;
    }

    @Test
    public void onlyANameNoMenuHasIsReported() {
        assertFalse(this.consoleAfterLoading().contains("main-menu in config.yml"));

        Configuration.mainMenu = "runtime_missing";
        assertTrue(this.consoleAfterLoading().contains("main-menu in config.yml is \"runtime_missing\""));
    }

    @Test
    public void theSwapKeySwapsTheItems() throws IOException {
        Menu hub = this.load("hub", "size: 9\nname: \"Hub\"\nitems: {}\n");
        Configuration.useSwapItemOffHandKeyToOpenMainMenu = true;
        PlayerMock player = this.player();

        assertFalse(swap(player).isCancelled());
        assertEquals(0, messages(player).size());

        Configuration.mainMenu = "runtime_hub";
        assertTrue(swap(player).isCancelled(), "with a main menu the key still opens it");
        this.ticks(3L);
        assertSame(hub, view(player).getMenuInventory());
    }

    private PlayerMock playerOnTheMainMenuButton() throws IOException {
        Menu first = this.load("first", "size: 9\nname: \"First\"\nitems:\n"
                + "  go:\n    type: INVENTORY\n    inventory: runtime_second\n    slot: 0\n" + item("CHEST"));
        this.load("second", "size: 9\nname: \"Second\"\nitems:\n"
                + "  main:\n    type: MAINMENU\n    slot: 0\n" + item("OAK_DOOR"));
        PlayerMock player = this.player();
        this.open(player, first);
        this.click(player, 0);
        messages(player);
        return player;
    }

    @Test
    public void theButtonClosesTheMenuAndSaysThereIsNoMainMenu() throws IOException {
        PlayerMock player = this.playerOnTheMainMenuButton();

        this.click(player, 0);

        assertFalse(holder(player) instanceof MenuView, "no menu stays open, not even the first of the history");
        assertTrue(messages(player).stream().anyMatch(message -> message.contains(NO_MAIN_MENU)));
    }

    @Test
    public void theButtonOpensTheMainMenuWithoutHistory() throws IOException {
        Menu hub = this.load("hub", "size: 9\nname: \"Hub\"\nitems: {}\n");
        Configuration.mainMenu = "runtime_hub";
        PlayerMock player = this.playerOnTheMainMenuButton();

        this.click(player, 0);

        assertSame(hub, view(player).getMenuInventory());
        assertTrue(this.manager.session(player).history().isEmpty());
    }

    @Test
    public void theCommandSaysThereIsNoMainMenu() {
        PlayerMock player = this.player();
        player.setOp(true);
        messages(player);

        server.dispatchCommand(player, "zmenu openMainMenu");
        this.ticks(3L);

        assertTrue(messages(player).stream().anyMatch(message -> message.contains(NO_MAIN_MENU)));
    }
}
