package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.animation.slot.settings.idle.ButtonIdleAnimation;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.inventory.hidden.HiddenClearInventoryMode;
import fr.maxlego08.menu.inventory.hidden.HiddenInventoryBridge;
import fr.maxlego08.menu.inventory.hidden.HiddenInventoryState;
import net.kyori.adventure.key.Key;
import fr.maxlego08.menu.api.menu.view.MenuView;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The menu side of {@code clear-inventory-type: nms} and {@code packet_event}: a {@link HiddenClearInventoryMode} and
 * its {@link HiddenInventoryBridge}, fed by real menus. The hooks never run on MockBukkit, so the packets are replaced
 * by a {@link RecordingHiddenInventory}: what it records is what a client would be sent.
 */
public class HiddenInventoryBridgeTest extends MenuRuntimeTestBase {

    private static final Key KEY = ZMenuKeys.key("hidden_test");
    private static final int BUTTON_SLOT = 4;

    private static RecordingHiddenInventory hiddenInventory;
    private static HiddenInventoryBridge bridge;

    @BeforeAll
    public static void registerMode() {
        hiddenInventory = new RecordingHiddenInventory(plugin);
        HiddenClearInventoryMode mode = new HiddenClearInventoryMode(KEY, hiddenInventory);
        plugin.getInventoryManager().getRegistries().writable(Registries.CLEAR_INVENTORY_MODE).register("test", mode);
        bridge = new HiddenInventoryBridge(hiddenInventory, mode);
    }

    @BeforeEach
    public void registerBridge() {
        hiddenInventory.sent.clear();
        this.manager.registerInventoryListener(bridge);
    }

    @AfterEach
    public void unregisterBridge() {
        this.manager.unregisterInventoryListener(bridge);
    }

    private Menu hidingMenu(String name) throws IOException {
        Menu menu = this.load(name, "size: 9\nname: \"Hidden\"\nclear-inventory: true\nclear-inventory-type: zmenu:hidden_test\n"
                + "items:\n  hand:\n    slot: " + BUTTON_SLOT + "\n" + item("GOLD_INGOT"));
        for (Button button : ((ContainerMenu) menu).getButtons()) button.setPlayerInventory(true);
        return menu;
    }

    private PlayerMock playerWithRealItems() {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItem(0, new ItemStack(Material.DIRT, 64));
        player.getInventory().setItem(BUTTON_SLOT, new ItemStack(Material.STONE, 32));
        player.getInventory().setItem(40, new ItemStack(Material.SHIELD));
        return player;
    }

    private static void assertRealItemsUntouched(PlayerMock player, String when) {
        assertEquals(new ItemStack(Material.DIRT, 64), player.getInventory().getItem(0), "slot 0 " + when);
        assertEquals(new ItemStack(Material.STONE, 32), player.getInventory().getItem(BUTTON_SLOT), "the button slot " + when);
        assertEquals(new ItemStack(Material.SHIELD), player.getInventory().getItem(40), "the off hand " + when);
    }

    private static HiddenInventoryState<String> state(PlayerMock player) {
        HiddenInventoryState<String> state = hiddenInventory.state(player.getUniqueId());
        assertNotNull(state, "the player has a hidden inventory state");
        return state;
    }

    @Test
    public void aMenuShownAgainAfterEscapeStillHidesTheInventory() throws IOException {
        Menu loaded = this.hidingMenu("hidden_prevent_close");
        Menu menu = ((ContainerMenu) loaded).toBuilder().preventClose(true).build();
        PlayerMock player = this.playerWithRealItems();
        this.open(player, menu);
        MenuView view = view(player);
        hiddenInventory.sent.clear();

        player.closeInventory(InventoryCloseEvent.Reason.PLAYER);
        this.ticks(3L);

        assertEquals(view, view(player));
        assertRealItemsUntouched(player, "once shown again");
        assertEquals(37, state(player).hiddenSlots().size());
        assertEquals("GOLD_INGOT", state(player).hidden(BUTTON_SLOT));
        assertEquals(List.of("GOLD_INGOT"), hiddenInventory.sentTo(BUTTON_SLOT));

        player.closeInventory();
        this.ticks(3L);
        assertFalse(state(player).isHiding());
        assertRealItemsUntouched(player, "once closed");
    }

    @Test
    public void openingHidesEverySlotAndShowsTheButtonsOneTickAfterTheMenuOpened() throws IOException {
        Menu menu = this.hidingMenu("hidden_open");
        PlayerMock player = this.playerWithRealItems();

        this.manager.open(player, menu, 1);
        assertTrue(hiddenInventory.sent.isEmpty(), "nothing is sent before the window: " + hiddenInventory.sent);
        this.ticks(2L);

        assertRealItemsUntouched(player, "while the menu is open");
        HiddenInventoryState<String> state = state(player);
        assertFalse(state.isOpening(), "the slots kept for the opening were sent");
        assertEquals(37, state.hiddenSlots().size(), "36 storage slots and the off hand: " + state.hiddenSlots());
        assertEquals(RecordingHiddenInventory.AIR, state.hidden(0));
        assertEquals(RecordingHiddenInventory.AIR, state.hidden(40));
        assertEquals("GOLD_INGOT", state.hidden(BUTTON_SLOT), "the button is shown over the real stone");
        assertEquals(37, hiddenInventory.sent.size(), "each slot is sent once: " + hiddenInventory.sent);
        assertEquals(List.of("GOLD_INGOT"), hiddenInventory.sentTo(BUTTON_SLOT));

        this.leave(player);
    }

    @Test
    public void leavingRevealsTheRealInventory() throws IOException {
        Menu menu = this.hidingMenu("hidden_leave");
        PlayerMock player = this.playerWithRealItems();
        this.open(player, menu);

        this.leave(player);

        assertRealItemsUntouched(player, "after leaving");
        assertFalse(state(player).isHiding(), "nothing is hidden any more");
        assertFalse(player.getInventory().contains(Material.GOLD_INGOT), "the button never was a real item");
    }

    @Test
    public void openingAMenuThatDoesNotHideStopsHiding() throws IOException {
        Menu hiding = this.hidingMenu("hidden_switch_a");
        Menu plain = this.load("hidden_switch_b", "size: 9\nname: \"Plain\"\nitems: {}\n");
        PlayerMock player = this.playerWithRealItems();
        this.open(player, hiding);
        assertTrue(state(player).isHiding());

        this.open(player, plain);

        assertFalse(state(player).isHiding(), "the plain menu shows the real inventory");
        assertRealItemsUntouched(player, "in the plain menu");
        this.leave(player);
    }

    @Test
    public void reopeningTheMenuShowsTheButtonAgain() throws IOException {
        Menu menu = this.hidingMenu("hidden_reopen");
        PlayerMock player = this.playerWithRealItems();
        this.open(player, menu);
        hiddenInventory.sent.clear();

        this.open(player, menu);

        assertEquals("GOLD_INGOT", state(player).hidden(BUTTON_SLOT));
        assertTrue(hiddenInventory.sentTo(BUTTON_SLOT).contains("GOLD_INGOT"), "the button is sent again: " + hiddenInventory.sent);
        assertRealItemsUntouched(player, "after reopening");
        this.leave(player);
    }

    @Test
    public void dyingRevealsTheRealInventory() throws IOException {
        Menu menu = this.hidingMenu("hidden_death");
        PlayerMock player = this.playerWithRealItems();
        this.open(player, menu);

        player.setHealth(0);
        this.ticks(3L);

        assertFalse(state(player).isHiding(), "the death closed the menu and revealed the inventory");
    }

    @Test
    public void aClickInTheWindowSendsTheInventoryAgainOnTheNextTickOnce() throws IOException {
        Menu menu = this.hidingMenu("hidden_click");
        PlayerMock player = this.playerWithRealItems();
        this.open(player, menu);
        HiddenInventoryState<String> state = state(player);

        hiddenInventory.onClickWindow(player);
        hiddenInventory.onClickWindow(player);
        assertFalse(state.queueResync(), "the second click joins the resync of the first");
        this.ticks(1L);

        assertTrue(state.queueResync(), "the resync ran, a new click queues another");
        state.resyncDone();
        assertEquals("GOLD_INGOT", state.hidden(BUTTON_SLOT), "the resync keeps the button shown");
        this.leave(player);
    }

    @Test
    public void theIdleAnimationIsDrawnOverTheHiddenSlot() throws IOException {
        Menu menu = this.hidingMenu("hidden_idle");
        File file = menu.getFile();
        List<MenuItem> frames = new ArrayList<>();
        for (Material material : List.of(Material.GOLD_INGOT, Material.DIAMOND, Material.EMERALD)) {
            frames.add(plugin.getItemStackService().load(file, Map.of("material", material.name())));
        }
        for (Button button : ((ContainerMenu) menu).getButtons()) {
            button.setIdleAnimation(ButtonIdleAnimation.of(frames, 100, true, false));
        }
        PlayerMock player = this.playerWithRealItems();

        this.manager.open(player, menu, 1);
        this.tick(40L);

        List<String> drawn = hiddenInventory.sentTo(BUTTON_SLOT);
        assertTrue(drawn.contains("DIAMOND") && drawn.contains("EMERALD"), "the frames are sent: " + drawn);
        assertFalse(drawn.contains("STONE"), "the real stone is never sent: " + drawn);
        assertRealItemsUntouched(player, "during the animation");
        try {
            this.leave(player);
        } catch (RuntimeException exception) {
            ignoreUnimplemented(exception);
        }
    }

    /**
     * One tick every 50 milliseconds: the animations time their frames with the clock. MockBukkit cannot cancel a
     * Paper task, which an animation does when it ends; that failure is ignored.
     */
    private void tick(long ticks) {
        for (long index = 0; index < ticks; index++) {
            try {
                Thread.sleep(50L);
                this.ticks(1L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            } catch (RuntimeException exception) {
                ignoreUnimplemented(exception);
            }
        }
    }

    private static void ignoreUnimplemented(RuntimeException exception) {
        if (!exception.getClass().getSimpleName().equals("UnimplementedOperationException")) throw exception;
    }
}
