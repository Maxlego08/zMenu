package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.registry.Registries;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code clear-inventory} never loses, overwrites or duplicates a player item, whatever happens while a menu is open.
 * One test per issue of {@code docs/clear-inventory-safety-plan.md} (C1-C19), named after it.
 *
 * <p>{@link HidingMode} stands for the PacketEvents mode {@code zmenu:packet_event}: it leaves the real items in
 * place.</p>
 */
public class MenuClearInventorySafetyTest extends MenuRuntimeTestBase {

    private final List<Listener> listeners = new ArrayList<>();
    private boolean antiDupe;

    @BeforeEach
    public void registerHidingMode() {
        this.antiDupe = Configuration.enableAntiDupe;
        if (!this.manager.getRegistries().registry(Registries.CLEAR_INVENTORY_MODE).contains(HidingMode.KEY)) {
            this.manager.getRegistries().writable(Registries.CLEAR_INVENTORY_MODE).register("test", new HidingMode());
        }
    }

    @AfterEach
    public void restoreSettings() {
        Configuration.enableAntiDupe = this.antiDupe;
        this.listeners.forEach(HandlerList::unregisterAll);
        this.listeners.clear();
    }

    private Menu clearing(String name) throws IOException {
        return this.load(name, "size: 9\nname: \"" + name + "\"\nclear-inventory: true\nitems:\n  stone:\n    slot: 0\n" + item("STONE"));
    }

    private Menu hiding(String name) throws IOException {
        return this.load(name, "size: 9\nname: \"" + name + "\"\nclear-inventory: true\nclear-inventory-type: zmenu:test_hiding\n"
                + "items:\n  stone:\n    slot: 0\n" + item("STONE"));
    }

    private Menu plain(String name) throws IOException {
        return this.load(name, "size: 9\nname: \"" + name + "\"\nitems: {}\n");
    }

    /**
     * A menu showing a gold ingot in the player inventory, at {@code slot}.
     */
    private Menu withPlayerButton(String name, int slot, boolean clearInventory, String extra) throws IOException {
        Menu menu = this.load(name, "size: 9\nname: \"" + name + "\"\nclear-inventory: " + clearInventory + "\n"
                + "items:\n  hand:\n    slot: " + slot + "\n" + item("GOLD_INGOT") + extra);
        for (Button button : ((ContainerMenu) menu).getButtons()) {
            button.setPlayerInventory(true);
        }
        return menu;
    }

    private PlayerMock playerWith(int slot, Material material, int amount) {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItem(slot, new ItemStack(material, amount));
        return player;
    }

    private static int count(Player player, Material material) {
        PlayerInventory inventory = player.getInventory();
        int total = 0;
        for (ItemStack itemStack : inventory.getContents()) {
            if (itemStack != null && itemStack.getType() == material) total += itemStack.getAmount();
        }
        ItemStack cursor = player.getItemOnCursor();
        if (cursor.getType() == material) total += cursor.getAmount();
        return total;
    }

    private static int count(List<ItemStack> items, Material material) {
        return items.stream().filter(Objects::nonNull).filter(itemStack -> itemStack.getType() == material).mapToInt(ItemStack::getAmount).sum();
    }

    private void listen(Listener listener) {
        this.listeners.add(listener);
        server.getPluginManager().registerEvents(listener, plugin);
    }

    @Test
    public void c1TheOffHandIsGivenBackWhenThePlayerQuits() throws IOException {
        Menu menu = this.clearing("c1");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);
        player.getInventory().setItemInOffHand(new ItemStack(Material.SHIELD));

        this.open(player, menu);
        player.disconnect();
        this.ticks(3L);

        assertEquals(Material.SHIELD, player.getInventory().getItemInOffHand().getType());
        assertEquals(12, count(player, Material.DIRT));
    }

    @Test
    public void c2SwitchingFromAStoringMenuToAHidingOneKeepsTheStoredItems() throws IOException {
        Menu storing = this.clearing("c2_storing");
        Menu hiding = this.hiding("c2_hiding");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, storing);
        this.open(player, hiding);
        this.leave(player);

        assertEquals(12, count(player, Material.DIRT));
    }

    @Test
    public void c3SwitchingFromAHidingMenuToAStoringOneDoesNotDuplicate() throws IOException {
        Menu hiding = this.hiding("c3_hiding");
        Menu storing = this.clearing("c3_storing");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, hiding);
        this.open(player, storing);
        this.leave(player);

        assertEquals(12, count(player, Material.DIRT));
    }

    @Test
    public void c4ItemsTakenInAHidingMenuDoNotComeBackOnAPlainMenu() throws IOException {
        Menu hiding = this.hiding("c4_hiding");
        Menu plain = this.plain("c4_plain");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, hiding);
        player.getInventory().removeItem(new ItemStack(Material.DIRT, 12));
        this.open(player, plain);
        this.leave(player);

        assertEquals(0, count(player, Material.DIRT));
    }

    @Test
    public void c5TheButtonsOfTheMenuLeftAreRemovedWithItsOwnMode() throws IOException {
        Menu storing = this.withPlayerButton("c5_storing", 5, true, "");
        Menu hiding = this.hiding("c5_hiding");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, storing);
        assertEquals(1, count(player, Material.GOLD_INGOT), "the button is shown");
        this.open(player, hiding);
        this.leave(player);

        assertEquals(0, count(player, Material.GOLD_INGOT));
    }

    @Test
    public void c6AnItemGivenInTheMenuIsKeptWhenSwitchingToAPlainMenu() throws IOException {
        Menu storing = this.clearing("c6_switch");
        Menu plain = this.plain("c6_switch_plain");
        PlayerMock player = this.playerWith(0, Material.DIRT, 12);

        this.open(player, storing);
        player.getInventory().addItem(new ItemStack(Material.EMERALD, 2));
        this.open(player, plain);
        this.leave(player);

        assertEquals(2, count(player, Material.EMERALD));
        assertEquals(12, count(player, Material.DIRT));
    }

    @Test
    public void c6AnItemGivenInTheMenuIsKeptWhenThePlayerQuits() throws IOException {
        Menu storing = this.clearing("c6_quit");
        PlayerMock player = this.playerWith(0, Material.DIRT, 12);

        this.open(player, storing);
        player.getInventory().addItem(new ItemStack(Material.EMERALD, 2));
        player.disconnect();
        this.ticks(3L);

        assertEquals(2, count(player, Material.EMERALD));
        assertEquals(12, count(player, Material.DIRT));
    }

    @Test
    public void c7AnItemGivenInTheSlotOfAHiddenButtonIsKept() throws IOException {
        Menu menu = this.withPlayerButton("c7_hidden", 0, true,
                "    view_requirement:\n      requirements:\n        - type: permission\n          permission: \"zmenu.test.nobody\"\n");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, menu);
        assertEquals(0, count(player, Material.GOLD_INGOT), "the button is hidden");
        player.getInventory().addItem(new ItemStack(Material.EMERALD, 2));
        this.leave(player);

        assertEquals(2, count(player, Material.EMERALD));
        assertEquals(12, count(player, Material.DIRT));
    }

    @Test
    public void c7AButtonShownLaterDoesNotOverwriteAGivenItem() throws IOException {
        Menu first = this.clearing("c7_first");
        Menu second = this.withPlayerButton("c7_second", 0, true, "");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, first);
        player.getInventory().addItem(new ItemStack(Material.EMERALD, 2));
        this.open(player, second);
        this.leave(player);

        assertEquals(2, count(player, Material.EMERALD));
        assertEquals(12, count(player, Material.DIRT));
        assertEquals(0, count(player, Material.GOLD_INGOT));
    }

    @Test
    public void c8AnOffHandItemGivenInTheMenuIsKept() throws IOException {
        Menu menu = this.clearing("c8");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);
        player.getInventory().setItemInOffHand(new ItemStack(Material.SHIELD));

        this.open(player, menu);
        player.getInventory().setItemInOffHand(new ItemStack(Material.TOTEM_OF_UNDYING));
        this.leave(player);

        assertEquals(1, count(player, Material.SHIELD));
        assertEquals(1, count(player, Material.TOTEM_OF_UNDYING));
        assertEquals(12, count(player, Material.DIRT));
    }

    @Test
    public void c9DyingDropsTheStoredItemsAndTheItemsGivenInTheMenuButNoButton() throws IOException {
        Menu menu = this.withPlayerButton("c9", 5, true, "");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);
        List<ItemStack> drops = new ArrayList<>();
        this.listen(new Listener() {
            @EventHandler(priority = EventPriority.MONITOR)
            public void onDeath(PlayerDeathEvent event) {
                drops.addAll(event.getDrops());
            }
        });

        this.open(player, menu);
        player.getInventory().addItem(new ItemStack(Material.EMERALD, 2));
        player.setHealth(0);
        this.ticks(3L);

        assertEquals(12, count(drops, Material.DIRT), drops.toString());
        assertEquals(2, count(drops, Material.EMERALD), drops.toString());
        assertEquals(0, count(drops, Material.GOLD_INGOT), drops.toString());
    }

    @Test
    public void c9KeepingTheInventoryLaterInTheDeathDropsNothingRestored() throws IOException {
        Menu menu = this.withPlayerButton("c9keep", 5, true, "");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);
        List<ItemStack> drops = new ArrayList<>();
        this.listen(new Listener() {
            @EventHandler(priority = EventPriority.NORMAL)
            public void keep(PlayerDeathEvent event) {
                event.setKeepInventory(true);
            }

            @EventHandler(priority = EventPriority.MONITOR)
            public void onDeath(PlayerDeathEvent event) {
                drops.addAll(event.getDrops());
            }
        });

        this.open(player, menu);
        player.setHealth(0);
        this.ticks(3L);

        assertEquals(0, count(drops, Material.DIRT), drops.toString());
    }

    @Test
    public void c10AButtonIsNotLeftInTheInventoryWhenThePlayerQuitsWithoutAntiDupe() throws IOException {
        Configuration.enableAntiDupe = false;
        Menu menu = this.withPlayerButton("c10", 5, true, "");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, menu);
        assertEquals(1, count(player, Material.GOLD_INGOT), "the button is shown");
        player.disconnect();
        this.ticks(3L);

        assertEquals(0, count(player, Material.GOLD_INGOT));
        assertEquals(12, count(player, Material.DIRT));
    }

    @Test
    public void c11ACancelledOpenLeavesTheInventoryAlone() throws IOException {
        Menu menu = this.withPlayerButton("c11", 5, true, "");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);
        this.listen(new Listener() {
            @EventHandler
            public void onOpen(InventoryOpenEvent event) {
                if (event.getInventory().getHolder() instanceof MenuView) event.setCancelled(true);
            }
        });

        this.open(player, menu);

        assertEquals(12, count(player, Material.DIRT));
        assertEquals(Material.DIRT, player.getInventory().getItem(3).getType());
        assertEquals(0, count(player, Material.GOLD_INGOT), "the buttons of the menu that did not open are gone");
        assertTrue(plugin.getClearedInventoryService().state(player).isEmpty());
        assertTrue(this.manager.session(player).currentMenu().isEmpty(), "the session does not show the menu");
    }

    @Test
    public void c11ACancelledOpenOverAClearingMenuKeepsThatMenuConsistent() throws IOException {
        Menu first = this.withPlayerButton("c11_first", 5, true, "");
        Menu cancelled = this.clearing("c11_cancelled");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);
        this.listen(new Listener() {
            @EventHandler
            public void onOpen(InventoryOpenEvent event) {
                if (event.getInventory().getHolder() instanceof MenuView view && view.getMenuInventory() == cancelled) event.setCancelled(true);
            }
        });

        this.open(player, first);
        this.open(player, cancelled);
        this.ticks(3L);

        if (holder(player) instanceof MenuView shown && !shown.isClosed()) {
            assertEquals(first, shown.getMenuInventory());
            assertEquals(0, count(player, Material.DIRT), "the first menu still empties the inventory");
            assertEquals(1, count(player, Material.GOLD_INGOT), "the first menu keeps its button");
        } else {
            assertEquals(12, count(player, Material.DIRT), "no menu is shown: the inventory is back");
        }

        this.leave(player);

        assertEquals(12, count(player, Material.DIRT));
        assertEquals(0, count(player, Material.GOLD_INGOT));
    }

    @Test
    public void c11AMenuWhoseBuildFailsLeavesTheInventoryAlone() throws IOException {
        Menu loaded = this.clearing("c11_throws");
        Button throwing = new Button() {
            @Override
            public void onInventoryOpen(@NotNull Player player, @NotNull MenuView inventory, @NotNull fr.maxlego08.menu.api.text.Placeholders placeholders) {
                throw new IllegalStateException("a button that cannot be built");
            }
        };
        throwing.setSlot(4);
        List<Button> buttons = new ArrayList<>(((ContainerMenu) loaded).getButtons());
        buttons.add(throwing);
        Menu menu = ((ContainerMenu) loaded).toBuilder().buttons(buttons).build();
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, menu);

        assertEquals(12, count(player, Material.DIRT));
        assertEquals(Material.DIRT, player.getInventory().getItem(3).getType());
        assertTrue(plugin.getClearedInventoryService().state(player).isEmpty());
        assertTrue(this.manager.session(player).currentMenu().isEmpty(), "the session does not show the menu");
    }

    @Test
    public void c11AnAsyncClearingMenuShownAfterThePreviousOneClosedStillEmptiesTheInventory() throws IOException {
        Menu first = this.clearing("c11_async_first");
        Menu async = this.clearing("c11_async");
        for (Button button : ((ContainerMenu) async).getButtons()) button.setOpenAsync(true);
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, first);
        this.manager.open(player, async, 1);
        player.openInventory(server.createInventory(null, 9));
        server.getScheduler().waitAsyncTasksFinished();
        this.ticks(5L);

        if (holder(player) instanceof MenuView shown && !shown.isClosed() && shown.getMenuInventory() == async) {
            assertEquals(0, count(player, Material.DIRT), "the async menu empties the inventory");
        }
        this.leave(player);

        assertEquals(12, count(player, Material.DIRT));
    }

    @Test
    public void c19AModeRemovedWhileItEmptiesAnInventoryStillGivesItBack() throws IOException {
        TemporaryMode temporary = new TemporaryMode();
        this.manager.getRegistries().writable(Registries.CLEAR_INVENTORY_MODE).register("test", temporary);
        Menu menu = this.load("c19", "size: 9\nname: \"c19\"\nclear-inventory: true\nclear-inventory-type: zmenu:test_temporary\nitems: {}\n");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, menu);
        assertEquals(0, count(player, Material.DIRT));
        this.manager.getRegistries().writable(Registries.CLEAR_INVENTORY_MODE).unregister(TemporaryMode.KEY);
        this.leave(player);

        assertEquals(12, count(player, Material.DIRT));
        assertTrue(plugin.getClearedInventoryService().state(player).isEmpty());
    }

    @Test
    public void c12ThePlayerDataSavedWhileTheMenuIsOpenGivesTheItemsBackAfterACrash() throws IOException {
        Menu menu = this.withPlayerButton("c12", 5, true, "");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, menu);
        player.getInventory().addItem(new ItemStack(Material.EMERALD, 2));
        ItemStack[] contents = player.getInventory().getContents().clone();

        PlayerMock rejoined = new PlayerMock(server, "Rejoined", UUID.randomUUID());
        rejoined.getInventory().setContents(contents);
        player.getPersistentDataContainer().copyTo(rejoined.getPersistentDataContainer(), true);
        server.addPlayer(rejoined);
        this.ticks(3L);

        assertEquals(12, count(rejoined, Material.DIRT));
        assertEquals(2, count(rejoined, Material.EMERALD));
        assertEquals(0, count(rejoined, Material.GOLD_INGOT));
    }

    @Test
    public void c13AGivenItemDoesNotStackOntoAButton() throws IOException {
        Configuration.enableAntiDupe = false;
        Menu menu = this.withPlayerButton("c13", 0, true, "");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, menu);
        player.getInventory().addItem(new ItemStack(Material.GOLD_INGOT, 5));
        this.leave(player);

        assertEquals(5, count(player, Material.GOLD_INGOT));
    }

    @Test
    public void c15ButtonsAreRemovedAsSoonAsTheMenuCloses() throws IOException {
        Menu menu = this.withPlayerButton("c15", 5, true, "");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, menu);
        assertEquals(1, count(player, Material.GOLD_INGOT), "the button is shown");
        player.closeInventory();

        assertEquals(0, count(player, Material.GOLD_INGOT), "no tick has passed yet");
    }

    @Test
    public void c16AButtonInAPlainMenuDoesNotOverwriteARealItem() throws IOException {
        Menu menu = this.withPlayerButton("c16", 0, false, "");
        PlayerMock player = this.playerWith(0, Material.DIAMOND, 3);

        this.open(player, menu);
        assertEquals(1, count(player, Material.GOLD_INGOT), "the button is shown");
        this.leave(player);

        assertEquals(3, count(player, Material.DIAMOND));
        assertEquals(0, count(player, Material.GOLD_INGOT));
    }

    @Test
    public void anItemSetAsideByAButtonComesBackInItsOwnSlot() throws IOException {
        Menu menu = this.withPlayerButton("slot_plain", 5, false, "");
        PlayerMock player = this.playerWith(5, Material.DIRT, 64);
        player.getInventory().setItem(1, new ItemStack(Material.EMERALD, 2));

        this.open(player, menu);
        this.leave(player);

        assertEquals(Material.DIRT, player.getInventory().getItem(5).getType(), "back in slot 5, not the first free slot");
        assertEquals(64, player.getInventory().getItem(5).getAmount());
        assertEquals(Material.EMERALD, player.getInventory().getItem(1).getType());
    }

    @Test
    public void switchingFromAPlainMenuToAClearingOneKeepsTheSlotOfTheSetAsideItem() throws IOException {
        Menu plain = this.withPlayerButton("slot_switch_plain", 0, false, "");
        Menu clearing = this.withPlayerButton("slot_switch_clearing", 0, true, "");
        PlayerMock player = this.playerWith(0, Material.DIRT, 64);

        this.open(player, plain);
        this.open(player, clearing);
        this.ticks(3L);
        this.leave(player);

        assertEquals(Material.DIRT, player.getInventory().getItem(0).getType(), "back in slot 0");
        assertEquals(64, count(player, Material.DIRT));
        assertEquals(0, count(player, Material.GOLD_INGOT));
    }

    /**
     * The in-game report: 64 dirt in slot 0, a packet-like menu with a button over slot 0, 5 dirt taken by a plugin,
     * then a plain menu and a clearing menu with buttons over slot 0, and back.
     */
    @Test
    public void itemsTakenThenSwitchingThroughMenusWithButtonsOverTheirSlotKeepTheirSlot() throws IOException {
        Menu hiding = this.load("slot_report_hiding", "size: 9\nname: \"h\"\nclear-inventory: true\nclear-inventory-type: zmenu:test_hiding\nitems: {}\n");
        Menu plain = this.withPlayerButton("slot_report_plain", 0, false, "");
        Menu clearing = this.withPlayerButton("slot_report_clearing", 0, true, "");
        PlayerMock player = this.playerWith(0, Material.DIRT, 64);

        this.open(player, hiding);
        player.getInventory().removeItem(new ItemStack(Material.DIRT, 5));
        this.open(player, plain);
        this.open(player, clearing);
        this.open(player, plain);
        this.ticks(3L);
        this.leave(player);

        assertEquals(Material.DIRT, player.getInventory().getItem(0).getType(), "back in slot 0");
        assertEquals(59, player.getInventory().getItem(0).getAmount());
        assertEquals(59, count(player, Material.DIRT));
        assertEquals(0, count(player, Material.GOLD_INGOT));
    }

    @Test
    public void c16AnItemSetAsideByAButtonIsGivenBackWhenThePlayerQuits() throws IOException {
        Menu menu = this.withPlayerButton("c16_quit", 0, false, "");
        PlayerMock player = this.playerWith(0, Material.DIAMOND, 3);

        this.open(player, menu);
        player.disconnect();
        this.ticks(3L);

        assertEquals(3, count(player, Material.DIAMOND));
        assertEquals(0, count(player, Material.GOLD_INGOT));
    }

    @Test
    public void c16AnItemSetAsideByAButtonSurvivesACrash() throws IOException {
        Menu menu = this.withPlayerButton("c16_crash", 0, false, "");
        PlayerMock player = this.playerWith(0, Material.DIAMOND, 3);

        this.open(player, menu);
        ItemStack[] contents = player.getInventory().getContents().clone();
        PlayerMock rejoined = new PlayerMock(server, "Rejoined16", UUID.randomUUID());
        rejoined.getInventory().setContents(contents);
        player.getPersistentDataContainer().copyTo(rejoined.getPersistentDataContainer(), true);
        server.addPlayer(rejoined);
        this.ticks(3L);

        assertEquals(3, count(rejoined, Material.DIAMOND));
        assertEquals(0, count(rejoined, Material.GOLD_INGOT));
    }

    @Test
    public void c16AnItemSetAsideIsGivenBackBeforeAClearingMenuEmptiesTheInventory() throws IOException {
        Menu plain = this.withPlayerButton("c16_plain", 0, false, "");
        Menu clearing = this.clearing("c16_clearing");
        PlayerMock player = this.playerWith(0, Material.DIAMOND, 3);

        this.open(player, plain);
        this.open(player, clearing);
        this.ticks(3L);
        assertEquals(0, count(player, Material.DIAMOND), "the clearing menu empties the inventory, the diamonds included");

        this.leave(player);

        assertEquals(3, count(player, Material.DIAMOND));
        assertEquals(0, count(player, Material.GOLD_INGOT));
    }

    @Test
    public void c17OtherPluginsSeeTheInventoryGivenBackWhenThePlayerQuits() throws IOException {
        Menu menu = this.clearing("c17");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);
        int[] seen = {-1};
        this.listen(new Listener() {
            @EventHandler(priority = EventPriority.LOW)
            public void onQuit(PlayerQuitEvent event) {
                seen[0] = count(event.getPlayer(), Material.DIRT);
            }
        });

        this.open(player, menu);
        player.disconnect();
        this.ticks(3L);

        assertEquals(12, seen[0]);
    }

    @Test
    public void c18AButtonCannotBeSwappedToTheOffHand() throws IOException {
        Configuration.enableAntiDupe = false;
        Menu menu = this.withPlayerButton("c18", 0, true, "");
        PlayerMock player = this.playerWith(3, Material.DIRT, 12);

        this.open(player, menu);
        player.getInventory().setHeldItemSlot(0);
        ItemStack button = player.getInventory().getItem(0);
        PlayerSwapHandItemsEvent event = new PlayerSwapHandItemsEvent(player, new ItemStack(Material.AIR), button);
        server.getPluginManager().callEvent(event);

        assertTrue(event.isCancelled());
    }

    /**
     * Takes the items out like the default mode, under its own key; unregistered during a test.
     */
    private static final class TemporaryMode implements ClearInventoryMode {

        private static final Key KEY = ZMenuKeys.key("test_temporary");

        @Override
        public @NotNull Key key() {
            return KEY;
        }

        @Override
        public boolean storesInventory() {
            return true;
        }

        @Override
        public void hideSlot(@NotNull Player player, int slot) {
        }

        @Override
        public void clearButtonSlot(@NotNull Player player, int slot) {
        }

        @Override
        public void reveal(@NotNull Player player) {
        }
    }

    /**
     * Leaves the real items in place, like {@code zmenu:packet_event}.
     */
    private static final class HidingMode implements ClearInventoryMode {

        private static final Key KEY = ZMenuKeys.key("test_hiding");

        @Override
        public @NotNull Key key() {
            return KEY;
        }

        @Override
        public boolean storesInventory() {
            return false;
        }

        @Override
        public void hideSlot(@NotNull Player player, int slot) {
        }

        @Override
        public void clearButtonSlot(@NotNull Player player, int slot) {
        }

        @Override
        public void reveal(@NotNull Player player) {
        }
    }
}
