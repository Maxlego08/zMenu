package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.event.ClickItemUseEvent;
import fr.maxlego08.menu.api.item.click.ClickItem;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@code cooldown}, {@code cooldown-actions} and {@code show-cooldown} of {@code open-with-item}.
 */
public class OpenItemCooldownTest extends ItemClickTestBase {

    private static final String WAIT = "cooldown-actions:\n  - type: message\n    messages:\n      - \"wait %cooldown%\"\n";

    @TempDir
    Path folder;

    private Menu menu(String name, String options) throws IOException {
        return this.menu(name, options, "");
    }

    private Menu menu(String name, String options, String menuOptions) throws IOException {
        return this.load(name, "size: 9\nname: \"" + name + "\"\nopen-with-item:\n  item:\n    material: PAPER\n    name: \"" + name + "\"\n"
                + options.indent(2) + menuOptions + "items: {}\n");
    }

    private void customItem(String id, String options) throws IOException {
        Path file = this.folder.resolve(id + ".yml");
        Files.writeString(file, id + ":\n  material: PAPER\n  name: \"Ticket\"\n" + options.indent(2));
        plugin.getItemManager().loadCustomItem(file.toFile());
    }

    private static ClickItem openItem(Menu menu) {
        return ((ContainerMenu) menu).openItem();
    }

    private static ItemStack given(PlayerMock player, Menu menu) {
        ItemStack item = plugin.getClickItemService().create(player, menu);
        assertNotNull(item);
        return item;
    }

    private PlayerMock holding(Menu menu) {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItemInMainHand(given(player, menu));
        messages(player);
        return player;
    }

    private boolean opens(PlayerMock player, Action action) {
        this.ticks(2L);
        click(player, action, player.getInventory().getItemInMainHand(), EquipmentSlot.HAND);
        this.ticks(3L);
        if (holder(player) == null) return false;
        this.leave(player);
        return true;
    }

    private boolean opens(PlayerMock player) {
        return this.opens(player, Action.RIGHT_CLICK_AIR);
    }

    private static @Nullable NamespacedKey group(ItemStack item) {
        return item.hasItemMeta() && item.getItemMeta().hasUseCooldown() ? item.getItemMeta().getUseCooldown().getCooldownGroup() : null;
    }

    private static void pause(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    public void thePlayerWaitsBetweenTwoOpenings() throws IOException {
        Menu menu = this.menu("cd_wait", "cooldown: 10\n" + WAIT);
        PlayerMock player = this.holding(menu);
        assertTrue(this.opens(player));
        assertEquals(List.of(), messages(player));
        assertFalse(this.opens(player));
        assertEquals(List.of("wait 10"), messages(player), "the time left, rounded up");
        assertTrue(this.opens(this.holding(menu)), "another player does not wait");
    }

    @Test
    public void theCooldownEnds() throws IOException {
        PlayerMock player = this.holding(this.menu("cd_short", "cooldown: 0.4\n" + WAIT));
        assertTrue(this.opens(player));
        assertFalse(this.opens(player));
        assertEquals(List.of("wait 1"), messages(player));
        pause(450);
        assertTrue(this.opens(player));
    }

    @Test
    public void withoutACooldownNobodyWaits() throws IOException {
        PlayerMock player = this.holding(this.menu("cd_none", ""));
        assertTrue(this.opens(player));
        assertTrue(this.opens(player));
    }

    @Test
    public void eachMenuHasItsOwnCooldown() throws IOException {
        Menu first = this.menu("cd_first", "cooldown: 60");
        Menu second = this.menu("cd_second", "cooldown: 60");
        PlayerMock player = this.holding(first);
        assertTrue(this.opens(player));
        player.getInventory().setItemInMainHand(given(player, second));
        assertTrue(this.opens(player));
        assertFalse(this.opens(player));
    }

    @Test
    public void aRefusedOpeningStartsNothing() throws IOException {
        Menu menu = this.menu("cd_refused", "cooldown: 60\nshow-cooldown: true\n" + WAIT,
                "open-requirement:\n  requirements:\n    - type: permission\n      permission: cooldown.open\n");
        PlayerMock player = this.holding(menu);
        player.setOp(false);
        assertFalse(this.opens(player));
        assertFalse(player.hasCooldown(Material.PAPER));
        assertEquals(List.of(), messages(player));
        player.addAttachment(plugin, "cooldown.open", true);
        assertTrue(this.opens(player));
    }

    @Test
    public void aCancelledUseStartsNothing() throws IOException {
        PlayerMock player = this.holding(this.menu("cd_cancelled", "cooldown: 60"));
        Listener listener = new Listener() {
            @EventHandler
            public void onUse(ClickItemUseEvent event) {
                event.setCancelled(true);
            }
        };
        server.getPluginManager().registerEvents(listener, plugin);
        assertFalse(this.opens(player));
        HandlerList.unregisterAll(listener);
        assertTrue(this.opens(player));
    }

    @Test
    public void theClickIsRefusedWhileWaiting() throws IOException {
        PlayerMock player = this.holding(this.menu("cd_click", "cooldown: 60"));
        assertTrue(this.opens(player, Action.RIGHT_CLICK_BLOCK));
        this.ticks(2L);
        assertTrue(isItemDenied(click(player, Action.RIGHT_CLICK_BLOCK, player.getInventory().getItemInMainHand(), EquipmentSlot.HAND)));
    }

    @Test
    public void theOverlayIsOnlyShownWhenAsked() throws IOException {
        PlayerMock player = this.holding(this.menu("cd_hidden", "cooldown: 60"));
        assertNull(group(player.getInventory().getItemInMainHand()));
        assertTrue(this.opens(player));
        assertFalse(player.hasCooldown(Material.PAPER));

        player = this.holding(this.menu("cd_shown", "cooldown: 7.5\nshow-cooldown: true"));
        assertTrue(this.opens(player));
        int left = player.getCooldown(Material.PAPER);
        assertTrue(left > 140 && left <= 150, "ticks left: " + left);
    }

    @Test
    public void eachMenuGreysItsOwnItemsOnly() throws IOException {
        PlayerMock player = this.player();
        ItemStack first = given(player, this.menu("cd_group_a", "cooldown: 60\nshow-cooldown: true"));
        ItemStack second = given(player, this.menu("cd_group_b", "cooldown: 60\nshow-cooldown: true"));
        assertNotNull(group(first));
        assertNotNull(group(second));
        assertNotEquals(group(first), group(second));
    }

    @Test
    public void anOrdinaryItemNeverGreysTheOthers() throws IOException {
        this.menu("cd_name", "cooldown: 60\nshow-cooldown: true\ntype: name");
        PlayerMock player = this.player();
        ItemStack paper = new ItemStack(Material.PAPER);
        paper.editMeta(meta -> meta.displayName(Component.text("cd_name")));
        player.getInventory().setItemInMainHand(paper);
        this.opens(player);
        assertFalse(player.hasCooldown(Material.PAPER), "every paper of the player would turn grey");
    }

    @Test
    public void everyItemOfTheMaterialIsGreyWhenTheMaterialOpens() throws IOException {
        this.load("cd_material", "size: 9\nname: \"M\"\nopen-with-item:\n  item:\n    material: COMPASS\n  type: material\n  cooldown: 60\n  show-cooldown: true\nitems: {}\n");
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(new ItemStack(Material.COMPASS));
        assertTrue(this.opens(player));
        assertTrue(player.hasCooldown(Material.COMPASS));
    }

    @Test
    public void anOldItemGetsItsGroupOnItsFirstClick() throws IOException {
        Menu menu = this.menu("cd_convert", "cooldown: 60\nshow-cooldown: true");
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(openItem(menu).item().build(player));
        assertNull(group(player.getInventory().getItemInMainHand()));
        assertTrue(this.opens(player));
        assertEquals(given(player, menu), player.getInventory().getItemInMainHand());
        assertTrue(player.hasCooldown(Material.PAPER));
    }

    @Test
    public void twoMenusMayShareAnItemWithTheOverlay() throws IOException {
        String item = "size: 9\nname: \"S\"\nopen-with-item:\n  item:\n    material: PAPER\n    name: \"Shared\"\n";
        Menu right = this.load("cd_shared_a", item + "  clicks: RIGHT\n  cooldown: 60\n  show-cooldown: true\nitems: {}\n");
        this.load("cd_shared_b", item + "  clicks: LEFT\nitems: {}\n");
        PlayerMock player = this.holding(right);
        assertTrue(this.opens(player, Action.RIGHT_CLICK_AIR));
        assertTrue(this.opens(player, Action.LEFT_CLICK_AIR), "the group of the first menu does not hide the item from the second");
    }

    @Test
    public void anEditedFileUpdatesTheItemsOfThePlayers() throws IOException {
        PlayerMock player = this.holding(this.menu("cd_edit", "cooldown: 60"));
        this.menu("cd_edit", "cooldown: 60\nshow-cooldown: true");
        plugin.getInventoryManager().getOpenItems().update(player);
        assertNotNull(group(player.getInventory().getItemInMainHand()));
        this.menu("cd_edit", "cooldown: 60");
        plugin.getInventoryManager().getOpenItems().update(player);
        assertNull(group(player.getInventory().getItemInMainHand()));
    }

    /**
     * The server refuses the item before any plugin sees the click on a block, while the overlay is shown.
     */
    private PlayerInteractEvent refusedByTheServer(PlayerMock player) {
        this.ticks(2L);
        PlayerInteractEvent event = event(player, Action.RIGHT_CLICK_BLOCK, player.getInventory().getItemInMainHand(), EquipmentSlot.HAND);
        event.setUseItemInHand(Event.Result.DENY);
        event.callEvent();
        this.ticks(3L);
        return event;
    }

    @Test
    public void theActionsRunOnABlockWithTheOverlay() throws IOException {
        PlayerMock player = this.holding(this.menu("cd_block", "cooldown: 60\nshow-cooldown: true\n" + WAIT));
        assertTrue(this.opens(player, Action.RIGHT_CLICK_BLOCK));
        assertEquals(Event.Result.DENY, this.refusedByTheServer(player).useInteractedBlock());
        assertEquals(List.of("wait 60"), messages(player));
        assertNull(holder(player));
    }

    @Test
    public void aClickRefusedByAnotherPluginStaysRefused() throws IOException {
        PlayerMock player = this.holding(this.menu("cd_region", "cooldown: 60\nshow-cooldown: true\n" + WAIT));
        this.refusedByTheServer(player);
        assertNull(holder(player), "no overlay: another plugin refused it");
        assertEquals(List.of(), messages(player));

        player = this.holding(this.menu("cd_vanilla", "cooldown: 60\n" + WAIT));
        player.setCooldown(Material.PAPER, 100);
        this.refusedByTheServer(player);
        assertNull(holder(player), "the overlay is not the one of the menu");
        assertEquals(List.of(), messages(player));
    }

    @Test
    public void aCustomItemHasTheCooldownToo() throws IOException {
        Menu menu = this.load("cd_custom", "size: 9\nname: \"C\"\nopen-with-item:\n  item-id: cd-ticket\n  cooldown: 60\n  show-cooldown: true\n" + WAIT.indent(2) + "items: {}\n");
        this.customItem("cd-ticket", "");
        PlayerMock player = this.holding(menu);
        ItemStack ticket = player.getInventory().getItemInMainHand().clone();
        assertNotNull(group(ticket));
        assertTrue(this.opens(player));
        assertTrue(player.hasCooldown(Material.PAPER));
        assertFalse(this.opens(player));
        assertEquals(List.of("wait 60"), messages(player));
        plugin.getItemManager().executeCheckInventoryItems(player);
        assertEquals(ticket, player.getInventory().getItemInMainHand(), "the check of the custom items keeps the group");
    }

    @Test
    public void theOptionsAreWritten() throws IOException {
        Menu menu = this.menu("cd_write", "cooldown: 2.5\nshow-cooldown: true\n" + WAIT);
        YamlConfiguration written = new YamlConfiguration();
        ((ContainerMenu) menu).serialize(written);
        assertEquals(2.5, written.getDouble("open-with-item.cooldown"));
        Menu read = this.load("cd_write_again", written.saveToString());
        assertEquals(Duration.ofMillis(2500), openItem(read).cooldown());
        assertTrue(openItem(read).showCooldown());
        assertEquals(1, openItem(read).cooldownActions().size());

        written = new YamlConfiguration();
        ((ContainerMenu) this.menu("cd_write_none", "")).serialize(written);
        for (String key : List.of("cooldown", "cooldown-actions", "show-cooldown")) assertFalse(written.contains("open-with-item." + key), key);
        ((ContainerMenu) this.menu("cd_write_whole", "cooldown: 10")).serialize(written);
        assertEquals("10", written.getString("open-with-item.cooldown"));
    }

    @Test
    public void aWrongCooldownIsReported() throws IOException {
        console();
        for (String wrong : List.of("-5", "soon")) {
            Menu menu = this.menu("cd_wrong", "cooldown: " + wrong);
            assertEquals(Duration.ZERO, openItem(menu).cooldown());
            String console = console();
            assertTrue(console.contains("cooldown") && console.contains(wrong), console);
        }
        this.menu("cd_useless", "show-cooldown: true");
        String console = console();
        assertTrue(console.contains("show-cooldown"), console);
    }
}
