package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.event.MenuOpenEvent;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code open-with-item}: which clicks open the menu.
 */
public class OpenWithItemTest extends ItemClickTestBase {

    private final List<Menu> loaded = new ArrayList<>();

    @AfterEach
    public void unload() {
        this.loaded.forEach(this.manager::deleteInventory);
        this.loaded.clear();
    }

    private Menu menu(String name, String item, String options) throws IOException {
        Menu menu = this.load(name, "size: 9\nname: \"" + name + "\"\nopen-with-item:\n  item:\n" + item.indent(4) + options.indent(2) + "items: {}\n");
        this.loaded.add(menu);
        return menu;
    }

    private Menu compass(String name) throws IOException {
        return this.menu(name, "material: COMPASS\nname: \"<gold>" + name + "\"", "actions: [RIGHT_CLICK_AIR, RIGHT_CLICK_BLOCK]");
    }

    private static ItemStack itemOf(Menu menu, Player player) {
        return ((ContainerMenu) menu).getOpenWithItem().getItemStack().build(player);
    }

    private void assertOpens(Menu menu, PlayerMock player) {
        this.ticks(3L);
        assertSame(menu, view(player).getMenuInventory());
    }

    private void assertNothingOpens(PlayerMock player) {
        this.ticks(3L);
        assertNull(holder(player));
    }

    @Test
    public void theItemOpensItsMenuWithTheClicksOfTheList() throws IOException {
        Menu menu = this.compass("open_click");
        for (Action action : List.of(Action.RIGHT_CLICK_AIR, Action.RIGHT_CLICK_BLOCK)) {
            PlayerMock player = this.player();
            assertTrue(isItemDenied(click(player, action, itemOf(menu, player), EquipmentSlot.HAND)), action.name());
            this.assertOpens(menu, player);
        }
        for (Action action : List.of(Action.LEFT_CLICK_AIR, Action.LEFT_CLICK_BLOCK)) {
            PlayerMock player = this.player();
            assertFalse(isItemDenied(click(player, action, itemOf(menu, player), EquipmentSlot.HAND)), action.name());
            this.assertNothingOpens(player);
        }
    }

    @Test
    public void anotherItemOrAnEmptyHandDoesNothing() throws IOException {
        Menu menu = this.compass("open_other");
        PlayerMock player = this.player();
        assertFalse(isItemDenied(rightClick(player, new ItemStack(Material.COMPASS))));
        assertFalse(isItemDenied(rightClick(player, new ItemStack(Material.DIRT))));
        assertFalse(isItemDenied(rightClick(player, null)));
        this.assertNothingOpens(player);
        rightClick(player, itemOf(menu, player));
        this.assertOpens(menu, player);
    }

    @Test
    public void theOffHandOpensToo() throws IOException {
        Menu menu = this.compass("open_offhand");
        PlayerMock player = this.player();
        click(player, Action.RIGHT_CLICK_AIR, new ItemStack(Material.DIRT), EquipmentSlot.HAND);
        click(player, Action.RIGHT_CLICK_AIR, itemOf(menu, player), EquipmentSlot.OFF_HAND);
        this.assertOpens(menu, player);
    }

    @Test
    public void theSameItemInBothHandsOpensOnce() throws IOException {
        Menu menu = this.compass("open_both");
        PlayerMock player = this.player();
        List<MenuOpenEvent> opened = new ArrayList<>();
        Listener listener = new Listener() {
            @EventHandler
            public void onOpen(MenuOpenEvent event) {
                opened.add(event);
            }
        };
        server.getPluginManager().registerEvents(listener, plugin);
        try {
            click(player, Action.RIGHT_CLICK_BLOCK, itemOf(menu, player), EquipmentSlot.HAND);
            click(player, Action.RIGHT_CLICK_BLOCK, itemOf(menu, player), EquipmentSlot.OFF_HAND);
            assertEquals(1, opened.size());
            this.ticks(2L);
            rightClick(player, itemOf(menu, player));
            assertEquals(2, opened.size(), "a later click counts");
        } finally {
            HandlerList.unregisterAll(listener);
        }
    }

    @Test
    public void theOtherHandIsNotUsedByTheSameClick() throws IOException {
        Menu menu = this.compass("open_torch");
        PlayerMock player = this.player();
        click(player, Action.RIGHT_CLICK_BLOCK, itemOf(menu, player), EquipmentSlot.HAND);
        assertTrue(isItemDenied(click(player, Action.RIGHT_CLICK_BLOCK, new ItemStack(Material.TORCH), EquipmentSlot.OFF_HAND)), "no torch is placed");
        this.ticks(2L);
        assertFalse(isItemDenied(click(player, Action.RIGHT_CLICK_BLOCK, new ItemStack(Material.TORCH), EquipmentSlot.OFF_HAND)));
    }

    @Test
    public void aClickAnotherPluginDeniedOpensNothing() throws IOException {
        Menu menu = this.compass("open_denied");
        PlayerMock player = this.player();
        Listener listener = new Listener() {
            @EventHandler
            public void onInteract(PlayerInteractEvent event) {
                event.setCancelled(true);
            }
        };
        server.getPluginManager().registerEvents(listener, plugin);
        try {
            click(player, Action.RIGHT_CLICK_BLOCK, itemOf(menu, player), EquipmentSlot.HAND);
            this.assertNothingOpens(player);
        } finally {
            HandlerList.unregisterAll(listener);
        }
        rightClick(player, itemOf(menu, player));
        this.assertOpens(menu, player);
    }

    @Test
    public void walkingOnABlockIsNotAClick() throws IOException {
        console();
        Menu menu = this.menu("open_physical", "material: COMPASS", "actions: [PHYSICAL]");
        String console = console();
        assertTrue(console.contains("PHYSICAL") && console.contains("does nothing"), console);
        assertTrue(console.contains("No click opens the menu"), console);
        PlayerMock player = this.player();
        event(player, Action.PHYSICAL, null, null).callEvent();
        event(player, Action.PHYSICAL, itemOf(menu, player), EquipmentSlot.HAND).callEvent();
        this.assertNothingOpens(player);
    }

    @Test
    public void anUnknownTypeIsReportedAndReadAsFull() throws IOException {
        console();
        Menu menu = this.menu("open_type", "material: COMPASS\nname: \"Type\"", "actions: [RIGHT_CLICK_AIR]\ntype: materiel");
        String console = console();
        assertTrue(console.contains("Unknown type materiel") && console.contains("material"), console);
        PlayerMock player = this.player();
        rightClick(player, new ItemStack(Material.COMPASS));
        this.assertNothingOpens(player);
        rightClick(player, itemOf(menu, player));
        this.assertOpens(menu, player);
    }

    @Test
    public void aValidItemIsNotReported() throws IOException {
        console();
        this.compass("open_quiet");
        this.manager.getOpenItems().reload();
        String console = console();
        assertFalse(console.contains("open-with-item") || console.contains("openWithItem"), console);
    }

    @Test
    public void theTypeMaterialOnlyReadsTheMaterial() throws IOException {
        Menu menu = this.menu("open_material", "material: COMPASS\nname: \"Any\"", "actions: [RIGHT_CLICK_AIR]\ntype: material");
        PlayerMock player = this.player();
        rightClick(player, new ItemStack(Material.CLOCK));
        this.assertNothingOpens(player);
        rightClick(player, new ItemStack(Material.COMPASS));
        this.assertOpens(menu, player);
    }

    @Test
    public void theItemIsReadForThePlayerWhoClicks() throws IOException {
        Menu menu = this.menu("open_placeholder", "material: COMPASS\nname: \"%zmenu_player_x%\"", "actions: [RIGHT_CLICK_AIR]");
        PlayerMock player = this.player();
        player.setLocation(new Location(player.getWorld(), 7, 64, 0));
        for (int click = 0; click < 2; click++) {
            rightClick(player, new ItemStack(Material.DIRT));
            rightClick(player, itemOf(menu, player));
            this.assertOpens(menu, player);
            this.leave(player);
        }
    }

    @Test
    public void aMaterialFromAPlaceholderFollowsItsValue() throws IOException {
        String[] value = {"COMPASS"};
        this.manager.getRegistries().writable(Registries.PLACEHOLDER).register(plugin, ZMenuPlaceholder.exact("click_material").text(context -> value[0]));
        Menu menu = this.menu("open_dynamic", "material: \"%zmenu_click_material%\"", "actions: [RIGHT_CLICK_AIR]\ntype: material");
        PlayerMock player = this.player();
        rightClick(player, new ItemStack(Material.COMPASS));
        this.assertOpens(menu, player);
        this.leave(player);

        value[0] = "CLOCK";
        rightClick(player, new ItemStack(Material.COMPASS));
        this.assertNothingOpens(player);
        rightClick(player, new ItemStack(Material.CLOCK));
        this.assertOpens(menu, player);
    }

    @Test
    public void aRemovedOrReloadedMenuIsFollowed() throws IOException {
        Menu menu = this.compass("open_reload");
        PlayerMock player = this.player();
        ItemStack item = itemOf(menu, player);
        rightClick(player, item);
        this.assertOpens(menu, player);
        this.leave(player);

        Menu reloaded = this.compass("open_reload");
        rightClick(player, item);
        this.assertOpens(reloaded, player);
        this.leave(player);

        this.manager.deleteInventory(reloaded);
        assertFalse(isItemDenied(rightClick(player, item)));
        this.assertNothingOpens(player);
    }

    @Test
    public void theMenusOfOtherPluginsAreFollowed() throws IOException, InventoryException {
        Plugin addon = MockBukkit.createMockPlugin("OpenItemAddon");
        File file = this.write("addon_menu", "size: 9\nname: \"Addon\"\nopen-with-item:\n  item:\n    material: CLOCK\n    name: \"Addon\"\n  actions: [RIGHT_CLICK_AIR]\nitems: {}\n");
        PlayerMock player = this.player();
        rightClick(player, new ItemStack(Material.CLOCK));

        Menu menu = this.manager.loadInventory(addon, file);
        ItemStack item = itemOf(menu, player);
        rightClick(player, item);
        this.assertOpens(menu, player);
        this.leave(player);

        this.manager.deleteInventories(addon);
        rightClick(player, item);
        this.assertNothingOpens(player);
    }

    @Test
    public void twoMenusWithTheSameItemAreReportedAndTheFirstNameWins() throws IOException {
        Menu second = this.menu("open_shared_b", "material: COMPASS\nname: \"Shared\"", "actions: [RIGHT_CLICK_AIR]");
        Menu first = this.menu("open_shared_a", "material: COMPASS\nname: \"Shared\"", "actions: [RIGHT_CLICK_AIR, LEFT_CLICK_AIR]");
        this.menu("open_shared_c", "material: COMPASS\nname: \"Shared\"", "actions: [LEFT_CLICK_BLOCK]");
        console();
        this.manager.getOpenItems().reload();
        String console = console();
        assertTrue(console.contains("open_shared_a and ") && console.contains("open_shared_b have the same open-with-item"), console);
        assertFalse(console.contains("open_shared_c"), "its click is another one: " + console);

        PlayerMock player = this.player();
        rightClick(player, itemOf(second, player));
        this.assertOpens(first, player);
        assertFalse(console().contains("the same open-with-item"), "said once");
    }

    @Test
    public void aRefusedPlayerDoesNotUseTheItemOtherwise() throws IOException {
        Menu menu = this.load("open_refused", "size: 9\nname: \"Refused\"\nopen-with-item:\n  item:\n    material: COMPASS\n    name: \"Refused\"\n  actions: [RIGHT_CLICK_AIR]\n"
                + "open-requirement:\n  requirements:\n    - type: permission\n      permission: \"open.refused\"\nitems: {}\n");
        this.loaded.add(menu);
        PlayerMock player = this.player();
        assertTrue(isItemDenied(rightClick(player, itemOf(menu, player))));
        this.assertNothingOpens(player);
    }
}
