package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.event.ClickItemUseEvent;
import fr.maxlego08.menu.api.event.MenuOpenEvent;
import fr.maxlego08.menu.api.item.click.ClickItem;
import fr.maxlego08.menu.api.item.click.ClickItemService;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.ViewState;
import fr.maxlego08.menu.click.PendingUse;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.locks.LockSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@code uses} of {@code open-with-item}: whatever happens to an opening, the player has as many uses as before, or
 * one less when they saw the menu.
 */
public class OpenItemUsesTest extends ItemClickTestBase {

    private static final String ASYNC = "items:\n  stone:\n    slot: 4\n    open-async: true\n" + item("STONE");
    private static final String LAST = "last-use-actions:\n  - type: message\n    messages: [\"last use\"]\n";

    @TempDir
    Path folder;
    private final List<Listener> listeners = new ArrayList<>();

    @AfterEach
    public void unregister() {
        this.listeners.forEach(HandlerList::unregisterAll);
    }

    private void listen(Listener listener) {
        this.listeners.add(listener);
        server.getPluginManager().registerEvents(listener, plugin);
    }

    private Menu menu(String name, String options, String menuOptions) throws IOException {
        return this.load(name, "size: 9\nname: \"" + name + "\"\nopen-with-item:\n  item:\n    material: PAPER\n    name: \"Ticket %uses%/%max-uses%\"\n"
                + options.indent(2) + menuOptions);
    }

    private Menu menu(String name, String options) throws IOException {
        return this.menu(name, options, "items: {}\n");
    }

    private void customItem(String id, String options) throws IOException {
        Path file = this.folder.resolve(id + ".yml");
        Files.writeString(file, id + ":\n  material: PAPER\n  name: \"Ticket %uses%/%max-uses%\"\n" + options.indent(2));
        plugin.getItemManager().loadCustomItem(file.toFile());
    }

    private static ClickItemService service() {
        return plugin.getClickItemService();
    }

    private static ItemStack ticket(PlayerMock player, Menu menu, int amount) {
        ItemStack item = service().create(player, menu);
        assertNotNull(item);
        return item.asQuantity(amount);
    }

    private PlayerMock holding(Menu menu, int amount) {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItemInMainHand(ticket(player, menu, amount));
        messages(player);
        return player;
    }

    private static ItemStack hand(PlayerMock player) {
        return player.getInventory().getItemInMainHand();
    }

    private void use(PlayerMock player, EquipmentSlot hand) {
        this.ticks(2L);
        click(player, Action.RIGHT_CLICK_AIR, player.getInventory().getItem(hand), hand);
    }

    private boolean opens(PlayerMock player, EquipmentSlot hand) {
        this.use(player, hand);
        this.ticks(3L);
        if (holder(player) == null) return false;
        this.leave(player);
        return true;
    }

    private boolean opens(PlayerMock player) {
        return this.opens(player, EquipmentSlot.HAND);
    }

    private static int uses(ItemStack item) {
        return item == null || item.isEmpty() ? 0 : service().usesLeft(item).orElse(0) * item.getAmount();
    }

    /**
     * @return the uses of every ticket the player has, in the inventory and on the ground
     */
    private static int uses(PlayerMock player) {
        int uses = 0;
        for (ItemStack item : player.getInventory().getContents()) uses += uses(item);
        for (Item item : player.getWorld().getEntitiesByClass(Item.class)) uses += uses(item.getItemStack());
        return uses;
    }

    private static String name(ItemStack item) {
        return PlainTextComponentSerializer.plainText().serialize(item.getItemMeta().displayName());
    }

    private static void fill(PlayerMock player) {
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (inventory.getItem(slot) == null) inventory.setItem(slot, new ItemStack(Material.DIRT, 64));
        }
    }

    @Test
    public void eachOpeningSpendsOneUseAndTheLastOneTheItem() throws IOException {
        PlayerMock player = this.holding(this.menu("uses_three", "uses: 3\n" + LAST), 1);
        assertEquals("Ticket 3/3", name(hand(player)));
        for (int left = 2; left > 0; left--) {
            assertTrue(this.opens(player));
            assertEquals(OptionalInt.of(left), service().usesLeft(hand(player)));
            assertEquals("Ticket " + left + "/3", name(hand(player)));
            assertEquals(List.of(), messages(player));
        }
        assertTrue(this.opens(player));
        assertEquals(List.of("last use"), messages(player));
        assertTrue(hand(player).isEmpty());
        assertEquals(0, uses(player));
    }

    @Test
    public void theOffHandPaysForItself() throws IOException {
        Menu menu = this.menu("uses_off", "uses: 3");
        PlayerMock player = this.holding(menu, 1);
        player.getInventory().setItemInOffHand(ticket(player, menu, 1));
        assertTrue(this.opens(player, EquipmentSlot.OFF_HAND));
        assertEquals(3, uses(hand(player)));
        assertEquals(2, uses(player.getInventory().getItemInOffHand()));
    }

    @Test
    public void oneItemOfAStackIsUsed() throws IOException {
        PlayerMock player = this.holding(this.menu("uses_stack", "uses: 3"), 5);
        assertTrue(this.opens(player));
        assertEquals(1, hand(player).getAmount());
        assertEquals(2, uses(hand(player)));
        assertEquals(14, uses(player));
        assertTrue(this.opens(player));
        assertEquals(13, uses(player));
        assertEquals(1, uses(hand(player)));
    }

    @Test
    public void aStackOfSingleUsesOnlyShrinks() throws IOException {
        PlayerMock player = this.holding(this.menu("uses_single", "uses: 1"), 3);
        fill(player);
        assertTrue(this.opens(player));
        assertEquals(2, hand(player).getAmount());
        assertTrue(player.getWorld().getEntitiesByClass(Item.class).isEmpty());
    }

    @Test
    public void theOthersOfAStackDropWithAFullInventory() throws IOException {
        PlayerMock player = this.holding(this.menu("uses_full", "uses: 3"), 5);
        fill(player);
        assertTrue(this.opens(player));
        assertEquals(2, uses(hand(player)));
        assertEquals(14, uses(player));
    }

    @Test
    public void usedItemsWithTheSameUsesStayInOneStack() throws IOException {
        Menu menu = this.menu("uses_same", "uses: 3");
        PlayerMock player = this.player();
        ItemStack first = service().withUses(player, ticket(player, menu, 1), 2);
        assertTrue(first.isSimilar(service().withUses(player, ticket(player, menu, 1), 2)));
        assertFalse(first.isSimilar(ticket(player, menu, 1)));
        assertEquals(ticket(player, menu, 1), service().withUses(player, first, 3), "with all its uses, it is a new one");
        player.getInventory().setItemInMainHand(first.asQuantity(4));
        assertTrue(this.opens(player));
        assertEquals(7, uses(player));
    }

    @Test
    public void aRefusedOpeningCostsNothing() throws IOException {
        Menu menu = this.menu("uses_refused", "uses: 2", "open-requirement:\n  requirements:\n    - type: permission\n      permission: uses.never\nitems: {}\n");
        PlayerMock player = this.holding(menu, 1);
        player.setOp(false);
        ItemStack before = hand(player).clone();
        assertFalse(this.opens(player));
        assertEquals(before, hand(player));
    }

    @Test
    public void aCancelledOpeningCostsNothing() throws IOException {
        PlayerMock player = this.holding(this.menu("uses_cancelled", "uses: 1\n" + LAST), 1);
        ItemStack before = hand(player).clone();
        Listener open = new Listener() {
            @EventHandler
            public void onOpen(MenuOpenEvent event) {
                event.setCancelled(true);
            }
        };
        this.listen(open);
        assertFalse(this.opens(player));
        assertEquals(before, hand(player));
        HandlerList.unregisterAll(open);

        Listener use = new Listener() {
            @EventHandler
            public void onUse(ClickItemUseEvent event) {
                event.setCancelled(true);
            }
        };
        this.listen(use);
        assertFalse(this.opens(player));
        assertEquals(before, hand(player));
        assertEquals(List.of(), messages(player));
    }

    private void refuseWindows() {
        this.listen(new Listener() {
            @EventHandler
            public void onWindow(InventoryOpenEvent event) {
                event.setCancelled(true);
            }
        });
    }

    @Test
    public void aMenuThatIsNotShownGivesTheUseBack() throws IOException {
        for (String options : List.of("", "clear-inventory: true\n", ASYNC)) {
            String items = options.equals(ASYNC) ? options : options + "items: {}\n";
            for (int uses : new int[]{1, 3}) {
                PlayerMock player = this.holding(this.menu("uses_failed", "uses: " + uses + "\n" + LAST, items), 1);
                player.getInventory().setItem(7, new ItemStack(Material.DIAMOND, 3));
                ItemStack before = hand(player).clone();
                this.refuseWindows();
                this.use(player, EquipmentSlot.HAND);
                this.tickUntilSettled(player);
                assertNull(holder(player));
                assertEquals(before, hand(player), "uses " + uses + " with " + options);
                assertEquals(new ItemStack(Material.DIAMOND, 3), player.getInventory().getItem(7));
                assertEquals(uses, uses(player));
                assertEquals(List.of(), messages(player));
                this.listeners.forEach(HandlerList::unregisterAll);
            }
        }
    }

    private void tickUntilSettled(PlayerMock player) {
        MenuView building = this.manager.session(player).currentView().orElse(null);
        long deadline = System.currentTimeMillis() + 2000L;
        while (building != null && building.state() == ViewState.OPENING && System.currentTimeMillis() < deadline) {
            this.ticks(1L);
            LockSupport.parkNanos(5_000_000L);
        }
        this.ticks(3L);
    }

    @Test
    public void theUseGoesBackToTheItemWhereverItIs() throws IOException {
        PlayerMock player = this.holding(this.menu("uses_moved", "uses: 3"), 1);
        this.refuseWindows();
        this.use(player, EquipmentSlot.HAND);
        assertEquals(2, uses(player));
        player.getInventory().setItem(20, hand(player).clone());
        player.getInventory().setItemInMainHand(null);
        this.ticks(3L);
        assertEquals(3, uses(player));
        assertNull(player.getInventory().getItem(20));
    }

    @Test
    public void anItemThatLeftMeanwhileIsNotDuplicated() throws IOException {
        PlayerMock player = this.holding(this.menu("uses_gone", "uses: 3"), 1);
        this.refuseWindows();
        this.use(player, EquipmentSlot.HAND);
        ItemStack gone = hand(player).clone();
        player.getInventory().setItemInMainHand(null);
        this.ticks(3L);
        assertEquals(1, uses(player), "the use only, as an item of one use");
        assertEquals(3, uses(gone) + uses(player));
    }

    @Test
    public void aFullInventoryKeepsTheItemForLater() throws IOException {
        PlayerMock player = this.holding(this.menu("uses_kept", "uses: 1"), 1);
        this.refuseWindows();
        this.use(player, EquipmentSlot.HAND);
        fill(player);
        this.ticks(3L);
        assertEquals(0, uses(player));
        this.listeners.forEach(HandlerList::unregisterAll);
        player.getInventory().setItem(3, null);
        this.open(player, this.load("uses_plain", "size: 9\nname: \"Plain\"\nitems: {}\n"));
        this.leave(player);
        assertEquals(1, uses(player));
    }

    @Test
    public void leavingBeforeTheMenuIsShownGivesTheUseBack() throws IOException {
        for (String items : List.of("items: {}\n", "clear-inventory: true\nitems: {}\n", ASYNC)) {
            for (int uses : new int[]{1, 3}) {
                PlayerMock player = this.holding(this.menu("uses_quit", "uses: " + uses + "\n" + LAST, items), 1);
                ItemStack before = hand(player).clone();
                this.use(player, EquipmentSlot.HAND);
                assertEquals(uses - 1, items.startsWith("clear") ? uses - 1 : uses(player));
                player.disconnect();
                assertEquals(before, hand(player), "uses " + uses + " with " + items);
                this.ticks(5L);
                assertEquals(before, hand(player), "given back once");
            }
        }
    }

    @Test
    public void stoppingTheServerGivesTheUseBackOnce() throws IOException {
        PlayerMock player = this.holding(this.menu("uses_stop", "uses: 3"), 1);
        this.refuseWindows();
        this.use(player, EquipmentSlot.HAND);
        plugin.getInventoryManager().getPendingUses().giveBackAll();
        assertEquals(3, uses(player));
        plugin.getInventoryManager().getPendingUses().giveBackAll();
        this.ticks(3L);
        assertEquals(3, uses(player));
    }

    @Test
    public void aPlayerWhoDiesBeforeTheMenuIsShownGetsTheUseBackLater() throws IOException {
        Menu plain = this.load("uses_after_death", "size: 9\nname: \"Plain\"\nitems: {}\n");
        for (String items : List.of("items: {}\n", "clear-inventory: true\nitems: {}\n", ASYNC)) {
            PlayerMock player = this.holding(this.menu("uses_dead", "uses: 1\n" + LAST, items), 1);
            this.use(player, EquipmentSlot.HAND);
            player.setHealth(0);
            this.tickUntilSettled(player);
            assertNull(holder(player), "the server closes the window of a dead player at once");
            assertEquals(0, uses(player));
            player.respawn();
            this.open(player, plain);
            this.leave(player);
            assertEquals(1, uses(player), items);
            assertEquals(List.of(), messages(player));
        }
    }

    @Test
    public void everyClearInventoryModeKeepsTheUses() throws IOException {
        for (String type : List.of("zmenu:pdc", "zmenu:packet_event", "zmenu:nms")) {
            Menu menu = this.menu("uses_clear", "uses: 3", "clear-inventory: true\nclear-inventory-type: \"" + type + "\"\nitems: {}\n");
            PlayerMock player = this.holding(menu, 2);
            assertTrue(this.opens(player), type);
            assertEquals(5, uses(player), type);
            assertEquals(2, uses(hand(player)), type);
        }
    }

    @Test
    public void twoClicksSpendOneUseWhileTheMenuIsBuilt() throws IOException {
        PlayerMock player = this.holding(this.menu("uses_twice", "uses: 3", ASYNC), 1);
        this.use(player, EquipmentSlot.HAND);
        click(player, Action.RIGHT_CLICK_AIR, hand(player), EquipmentSlot.HAND);
        assertEquals(2, uses(player));
        this.tickUntilSettled(player);
        assertNotNull(holder(player));
        this.leave(player);
        assertEquals(2, uses(player));
        assertTrue(this.manager.getPendingUses().offered(player) == null);
    }

    @Test
    public void aRequirementThatTakesTheItemOpensNothing() throws IOException {
        Menu menu = this.menu("uses_taken", "uses: 3");
        PlayerMock player = this.holding(menu, 1);
        this.listen(new Listener() {
            @EventHandler
            public void onOpen(MenuOpenEvent event) {
                event.getPlayer().getInventory().setItemInMainHand(null);
            }
        });
        assertFalse(this.opens(player));
        assertEquals(0, uses(player));
    }

    @Test
    public void theMenuShownInsteadIsPaid() throws IOException {
        Menu menu = this.menu("uses_replaced", "uses: 3\ncooldown: 60");
        Menu other = this.load("uses_other", "size: 9\nname: \"Other\"\nitems: {}\n");
        PlayerMock player = this.holding(menu, 1);
        this.listen(new Listener() {
            @EventHandler
            public void onOpen(MenuOpenEvent event) {
                if (event.getMenu() != menu) return;
                event.setCancelled(true);
                manager.open(event.getRequest().withMenu(other));
            }
        });
        this.use(player, EquipmentSlot.HAND);
        this.ticks(3L);
        assertSame(other, view(player).getMenuInventory());
        this.leave(player);
        assertEquals(2, uses(player));
        assertFalse(this.opens(player), "the cooldown started too");
        assertEquals(2, uses(player));
    }

    /**
     * What the Bedrock hook does: it cancels the event and sends a form.
     */
    @Test
    public void aFormShownInsteadIsPaid() throws IOException {
        Menu menu = this.menu("uses_form", "uses: 1\n" + LAST);
        PlayerMock player = this.holding(menu, 1);
        this.listen(new Listener() {
            @EventHandler
            public void onOpen(MenuOpenEvent event) {
                event.setCancelled(true);
                PendingUse pendingUse = manager.getPendingUses().offered(event.getPlayer());
                assertTrue(pendingUse.take());
                pendingUse.shown();
                pendingUse.runLastUse();
            }
        });
        assertFalse(this.opens(player));
        assertEquals(0, uses(player));
        assertEquals(List.of("last use"), messages(player));
        assertNull(manager.getPendingUses().offered(player));
    }

    @Test
    public void aMenuOpenedByAnotherWayCostsNothing() throws IOException {
        Menu menu = this.menu("uses_command", "uses: 1");
        PlayerMock player = this.holding(menu, 1);
        this.open(player, menu);
        this.leave(player);
        assertEquals(1, uses(player));
    }

    @Test
    public void aReloadKeepsTheUses() throws IOException {
        PlayerMock player = this.holding(this.menu("uses_reload", "uses: 5"), 1);
        assertTrue(this.opens(player));
        this.load("uses_reload", "size: 9\nname: \"R\"\nopen-with-item:\n  item:\n    material: BOOK\n    name: \"New %uses%\"\n  uses: 5\nitems: {}\n");
        this.manager.getOpenItems().update(player);
        assertEquals(Material.BOOK, hand(player).getType());
        assertEquals(4, uses(player));
        this.menu("uses_reload", "uses: 3");
        assertEquals(3, uses(player), "never more than the file says");
        this.menu("uses_reload", "");
        this.manager.getOpenItems().update(player);
        this.menu("uses_reload", "uses: 5");
        assertEquals(4, uses(player), "taking uses out of the file and back does not refill the item");
    }

    @Test
    public void onlyATicketOfZMenuOpensWhenOrdinaryItemsLookTheSame() throws IOException {
        console();
        Menu menu = this.load("uses_ordinary", "size: 9\nname: \"O\"\nopen-with-item:\n  item:\n    material: COMPASS\n  type: material\n  uses: 2\nitems: {}\n");
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(new ItemStack(Material.COMPASS));
        assertFalse(this.opens(player));
        player.getInventory().setItemInMainHand(ticket(player, menu, 1));
        assertTrue(this.opens(player));
        String console = console();
        assertTrue(console.contains("uses_ordinary") && console.contains("limited number of uses"), console);
    }

    @Test
    public void anOldItemStartsWithAllItsUses() throws IOException {
        Menu menu = this.load("uses_old", "size: 9\nname: \"O\"\nopen-with-item:\n  item:\n    material: PAPER\n    name: \"Old\"\n  uses: 3\nitems: {}\n");
        PlayerMock player = this.player();
        ItemStack old = ((ContainerMenu) menu).openItem().item().build(player);
        old.setAmount(2);
        player.getInventory().setItemInMainHand(old);
        assertTrue(this.opens(player));
        assertEquals(2, uses(hand(player)));
        assertEquals(5, uses(player));
    }

    @Test
    public void aCustomItemHasUsesToo() throws IOException {
        Menu menu = this.load("uses_custom", "size: 9\nname: \"C\"\nopen-with-item:\n  item-id: uses-ticket\n  uses: 2\nitems: {}\n");
        this.customItem("uses-ticket", "");
        PlayerMock player = this.holding(menu, 2);
        assertEquals("Ticket 2/2", name(hand(player)));
        assertTrue(this.opens(player));
        assertEquals("Ticket 1/2", name(hand(player)));
        assertEquals(3, uses(player));
        ItemStack used = hand(player).clone();
        plugin.getItemManager().executeCheckInventoryItems(player);
        assertEquals(used, hand(player), "the check of the custom items does not refill it");
        assertTrue(this.opens(player));
        assertEquals(2, uses(player));
    }

    @Test
    public void onClickHasUsesToo() throws IOException {
        this.customItem("uses-wand", "mechanics:\n  on-click:\n    uses: 2\n    click-target: both\n    actions:\n      - type: message\n        messages: [\"wand\"]\n"
                + LAST.indent(4));
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItemInMainHand(plugin.getItemManager().createItem(player, "uses-wand").asQuantity(2));
        messages(player);
        assertTrue(isItemDenied(click(player, Action.RIGHT_CLICK_BLOCK, hand(player), EquipmentSlot.HAND)), "the server must not use the item too");
        assertEquals("Ticket 1/2", name(hand(player)));
        assertEquals(1, hand(player).getAmount());
        assertEquals(List.of("wand"), messages(player));
        this.use(player, EquipmentSlot.HAND);
        assertEquals(List.of("wand", "last use"), messages(player));
        assertTrue(hand(player).isEmpty());
        int left = 0;
        for (ItemStack item : player.getInventory().getContents()) left += item == null ? 0 : item.getAmount();
        assertEquals(1, left);
    }

    /**
     * The server takes the swing of the arm after a right click or a dropped item for a left click in the air.
     */
    @Test
    public void theSwingOfTheArmIsNotAClick() throws IOException {
        this.customItem("uses-swing", "mechanics:\n  on-click:\n    uses: 9\n    actions:\n      - type: message\n        messages: [\"wand\"]\n");
        this.customItem("uses-left", "mechanics:\n  on-click:\n    click-types: [LEFT]\n    actions:\n      - type: message\n        messages: [\"left\"]\n");
        PlayerMock player = this.player();
        player.getInventory().clear();
        for (Action right : List.of(Action.RIGHT_CLICK_AIR, Action.RIGHT_CLICK_BLOCK)) {
            for (int later = 0; later < 2; later++) {
                player.getInventory().setItemInMainHand(plugin.getItemManager().createItem(player, "uses-swing"));
                messages(player);
                click(player, right, hand(player), EquipmentSlot.HAND);
                this.ticks(later);
                click(player, Action.LEFT_CLICK_AIR, hand(player), EquipmentSlot.HAND);
                assertEquals(List.of("wand"), messages(player));
                assertEquals("Ticket 8/9", name(hand(player)));
                this.ticks(2L);
            }
        }
        click(player, Action.LEFT_CLICK_AIR, hand(player), EquipmentSlot.HAND);
        assertEquals("Ticket 7/9", name(hand(player)), "a real left click counts");
        this.ticks(2L);

        player.getInventory().setItemInMainHand(plugin.getItemManager().createItem(player, "uses-swing").asQuantity(2));
        Item dropped = player.getWorld().dropItem(player.getLocation(), hand(player).asOne());
        hand(player).setAmount(1);
        server.getPluginManager().callEvent(new PlayerDropItemEvent(player, dropped));
        dropped.remove();
        messages(player);
        click(player, Action.LEFT_CLICK_AIR, hand(player), EquipmentSlot.HAND);
        assertEquals("Ticket 9/9", name(hand(player)));
        assertEquals(List.of(), messages(player));
        this.ticks(2L);

        player.getInventory().setItemInMainHand(plugin.getItemManager().createItem(player, "uses-left"));
        click(player, Action.RIGHT_CLICK_AIR, hand(player), EquipmentSlot.HAND);
        click(player, Action.LEFT_CLICK_AIR, hand(player), EquipmentSlot.HAND);
        assertEquals(List.of(), messages(player), "a right click is not a left one");
    }

    @Test
    public void theOptionsAreWritten() throws IOException {
        Menu menu = this.menu("uses_write", "uses: 4\n" + LAST);
        YamlConfiguration written = new YamlConfiguration();
        ((ContainerMenu) menu).serialize(written);
        ClickItem read = ((ContainerMenu) this.load("uses_write_again", written.saveToString())).openItem();
        assertEquals(4, read.uses());
        assertEquals(1, read.lastUseActions().size());
    }

    @Test
    public void aWrongNumberIsReported() throws IOException {
        for (String wrong : List.of("0", "-2", "many")) {
            console();
            Menu menu = this.menu("uses_wrong", "uses: " + wrong);
            assertEquals(0, ((ContainerMenu) menu).openItem().uses());
            String console = console();
            assertTrue(console.contains("uses " + wrong), console);
        }
        this.menu("uses_useless", LAST);
        assertTrue(console().contains("last-use-actions"));
    }
}
