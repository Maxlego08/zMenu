package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.event.ClickItemUseEvent;
import fr.maxlego08.menu.api.item.click.ClickFilter;
import fr.maxlego08.menu.api.item.click.ClickHand;
import fr.maxlego08.menu.api.item.click.ClickItem;
import fr.maxlego08.menu.api.item.click.ClickItemService;
import fr.maxlego08.menu.api.item.click.ClickTarget;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The options of {@code open-with-item}: {@code clicks}, {@code target}, {@code hand}, {@code priority}, {@code page},
 * {@code data} and {@code item-id}, and what the API gives for them.
 */
public class OpenItemOptionsTest extends ItemClickTestBase {

    private static final Action[] CLICKS = {Action.LEFT_CLICK_AIR, Action.LEFT_CLICK_BLOCK, Action.RIGHT_CLICK_AIR, Action.RIGHT_CLICK_BLOCK};

    @TempDir
    Path folder;

    private Menu menu(String name, String options) throws IOException {
        return this.load(name, "size: 9\nname: \"" + name + "\"\nopen-with-item:\n  item:\n    material: PAPER\n    name: \"" + name + "\"\n" + options.indent(2) + "items: {}\n");
    }

    private void customItem(String id, String options) throws IOException {
        Path file = this.folder.resolve(id + ".yml");
        Files.writeString(file, id + ":\n  material: PAPER\n  name: \"Ticket\"\n" + options.indent(2));
        plugin.getItemManager().loadCustomItem(file.toFile());
    }

    private static ClickItem openItem(Menu menu) {
        return ((ContainerMenu) menu).openItem();
    }

    private static ClickItemService service() {
        return plugin.getClickItemService();
    }

    private PlayerMock holder(Menu menu, EquipmentSlot hand) {
        PlayerMock player = this.player();
        player.getInventory().clear();
        ItemStack item = service().create(player, menu);
        assertNotNull(item);
        player.getInventory().setItem(hand, item);
        return player;
    }

    private boolean opened(PlayerMock player, Menu menu) {
        this.ticks(3L);
        if (holder(player) == null) return false;
        assertSame(menu, view(player).getMenuInventory());
        this.leave(player);
        return true;
    }

    private boolean opens(Menu menu, Action action, EquipmentSlot hand, boolean sneaking) {
        PlayerMock player = this.holder(menu, hand);
        player.setSneaking(sneaking);
        click(player, action, player.getInventory().getItem(hand), hand);
        return this.opened(player, menu);
    }

    private List<Action> opening(Menu menu, boolean sneaking) {
        List<Action> actions = new ArrayList<>();
        for (Action action : CLICKS) {
            if (this.opens(menu, action, EquipmentSlot.HAND, sneaking)) actions.add(action);
        }
        return actions;
    }

    private PlayerInteractEntityEvent clickEntity(PlayerMock player, EntityType type) {
        Entity entity = player.getWorld().spawnEntity(player.getLocation(), type);
        PlayerInteractEntityEvent event = new PlayerInteractEntityEvent(player, entity, EquipmentSlot.HAND);
        event.callEvent();
        return event;
    }

    private Menu written(Menu menu, String name) throws IOException {
        YamlConfiguration written = new YamlConfiguration();
        ((ContainerMenu) menu).serialize(written);
        return this.load(name, written.saveToString());
    }

    private static String console(String after) {
        String console = console();
        assertTrue(console.contains(after), console);
        return console;
    }

    @Test
    public void aRightClickOpensByDefault() throws IOException {
        Menu menu = this.menu("opt_default", "");
        List<Action> right = List.of(Action.RIGHT_CLICK_AIR, Action.RIGHT_CLICK_BLOCK);
        assertEquals(right, this.opening(menu, false));
        assertEquals(right, this.opening(menu, true));
        assertTrue(this.opens(menu, Action.RIGHT_CLICK_AIR, EquipmentSlot.OFF_HAND, false));
    }

    @Test
    public void theClicksAreRead() throws IOException {
        Menu menu = this.menu("opt_clicks", "clicks: [LEFT, SHIFT_RIGHT]");
        assertEquals(List.of(Action.LEFT_CLICK_AIR, Action.LEFT_CLICK_BLOCK), this.opening(menu, false));
        assertEquals(List.of(Action.RIGHT_CLICK_AIR, Action.RIGHT_CLICK_BLOCK), this.opening(menu, true));
        assertEquals(List.of(CLICKS), this.opening(this.menu("opt_all", "clicks: [ALL]"), true));
        assertEquals(List.of(Action.LEFT_CLICK_AIR, Action.LEFT_CLICK_BLOCK), this.opening(this.menu("opt_one", "clicks: left"), false), "one click, not in a list");
    }

    @Test
    public void theTargetIsRead() throws IOException {
        assertEquals(List.of(Action.RIGHT_CLICK_AIR), this.opening(this.menu("opt_air", "target: air"), false));
        assertEquals(List.of(Action.RIGHT_CLICK_BLOCK), this.opening(this.menu("opt_block", "target: BLOCK"), false));
        assertEquals(List.of(), this.opening(this.menu("opt_entity", "target: entity"), false));
        assertEquals(List.of(Action.RIGHT_CLICK_AIR, Action.RIGHT_CLICK_BLOCK), this.opening(this.menu("opt_any", "target: any"), false));
    }

    @Test
    public void theHandIsRead() throws IOException {
        Menu main = this.menu("opt_main", "hand: main");
        assertTrue(this.opens(main, Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, false));
        assertFalse(this.opens(main, Action.RIGHT_CLICK_AIR, EquipmentSlot.OFF_HAND, false));
        Menu off = this.menu("opt_off", "hand: off");
        assertFalse(this.opens(off, Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, false));
        assertTrue(this.opens(off, Action.RIGHT_CLICK_AIR, EquipmentSlot.OFF_HAND, false));
    }

    @Test
    public void anEntityIsATarget() throws IOException {
        for (String target : List.of("entity", "any")) {
            Menu menu = this.menu("opt_on_" + target, "target: " + target);
            PlayerMock player = this.holder(menu, EquipmentSlot.HAND);
            assertTrue(this.clickEntity(player, EntityType.VILLAGER).isCancelled(), "the villager does not trade");
            assertTrue(this.opened(player, menu));
        }
        Menu both = this.menu("opt_on_both", "target: both");
        PlayerMock player = this.holder(both, EquipmentSlot.HAND);
        assertFalse(this.clickEntity(player, EntityType.VILLAGER).isCancelled());
        assertFalse(this.opened(player, both));
    }

    @Test
    public void aClickOnAnEntityOpensOnce() throws IOException {
        Menu menu = this.menu("opt_once", "target: any");
        PlayerMock player = this.holder(menu, EquipmentSlot.HAND);
        List<ClickItemUseEvent> uses = new ArrayList<>();
        Listener listener = new Listener() {
            @EventHandler
            public void onUse(ClickItemUseEvent event) {
                uses.add(event);
            }
        };
        server.getPluginManager().registerEvents(listener, plugin);
        try {
            this.clickEntity(player, EntityType.COW);
            assertTrue(isItemDenied(rightClick(player, player.getInventory().getItemInMainHand())), "the server gets the same click again, in the air");
            assertEquals(1, uses.size());
        } finally {
            HandlerList.unregisterAll(listener);
        }
    }

    @Test
    public void anArmorStandIsAnEntityToo() throws IOException {
        Menu menu = this.menu("opt_stand", "target: entity");
        PlayerMock player = this.holder(menu, EquipmentSlot.HAND);
        Entity stand = player.getWorld().spawnEntity(player.getLocation(), EntityType.ARMOR_STAND);
        PlayerInteractAtEntityEvent event = new PlayerInteractAtEntityEvent(player, stand, new Vector(), EquipmentSlot.HAND);
        event.callEvent();
        assertTrue(event.isCancelled());
        assertTrue(this.opened(player, menu));
    }

    @Test
    public void hittingAnEntityIsALeftClick() throws IOException {
        Menu menu = this.menu("opt_hit", "clicks: [LEFT]\ntarget: entity");
        PlayerMock player = this.holder(menu, EquipmentSlot.HAND);
        Entity cow = player.getWorld().spawnEntity(player.getLocation(), EntityType.COW);
        PrePlayerAttackEntityEvent hit = new PrePlayerAttackEntityEvent(player, cow, true);
        hit.callEvent();
        assertTrue(hit.isCancelled(), "the cow is not hurt");
        assertTrue(this.opened(player, menu));
        assertFalse(this.clickEntity(player, EntityType.VILLAGER).isCancelled(), "a right click is another click");
    }

    @Test
    public void theOldActionsStillOpenTheSameClicks() throws IOException {
        Menu mixed = this.menu("opt_mixed", "actions: [LEFT_CLICK_AIR, RIGHT_CLICK_BLOCK]");
        for (Menu menu : List.of(mixed, this.written(mixed, "opt_mixed_again"))) {
            for (boolean sneaking : new boolean[]{false, true}) {
                assertEquals(List.of(Action.LEFT_CLICK_AIR, Action.RIGHT_CLICK_BLOCK), this.opening(menu, sneaking));
            }
        }
        assertEquals(List.of(Action.RIGHT_CLICK_AIR), this.opening(this.menu("opt_old_air", "actions: [RIGHT_CLICK_AIR]"), false));
    }

    @Test
    public void theOldActionsAreWrittenAsClicks() throws IOException {
        YamlConfiguration written = new YamlConfiguration();
        ((ContainerMenu) this.menu("opt_convert", "actions: [RIGHT_CLICK_BLOCK, LEFT_CLICK_BLOCK]")).serialize(written);
        assertEquals(Set.of("LEFT", "RIGHT", "SHIFT_LEFT", "SHIFT_RIGHT"), Set.copyOf(written.getStringList("open-with-item.clicks")));
        assertEquals("block", written.getString("open-with-item.target"));
        assertFalse(written.contains("open-with-item.actions"));
    }

    @Test
    public void everyOptionIsWrittenBack() throws IOException {
        Menu menu = this.menu("opt_write", "clicks: [SHIFT_LEFT]\ntarget: any\nhand: off\npriority: 4\npage: 3\ndata:\n  from: \"%player_name%\"\nusable: true");
        ClickItem read = openItem(this.written(menu, "opt_write_again"));
        assertEquals(ClickFilter.of(List.of(ClickType.SHIFT_LEFT), ClickTarget.ANY, ClickHand.OFF), read.filter());
        assertEquals(openItem(menu).filter(), read.filter());
        assertEquals(4, read.priority());
        assertEquals(3, read.page());
        assertEquals(Set.of("from"), read.data().keySet());
        assertTrue(read.usable());

        YamlConfiguration written = new YamlConfiguration();
        ((ContainerMenu) this.menu("opt_write_default", "")).serialize(written);
        assertEquals(Set.of("item", "clicks"), written.getConfigurationSection("open-with-item").getKeys(false));
    }

    @Test
    public void thePageAndTheValuesAreGivenToTheMenu() throws IOException {
        Menu menu = this.load("opt_data", """
                size: 9
                name: "Data"
                open-with-item:
                  item:
                    material: PAPER
                    name: "Data"
                  page: 2
                  data:
                    from: ticket
                    who: "%zmenu_player_world%"
                items:
                  shown:
                    slot: 0
                    page: 2
                    item:
                      material: STONE
                      name: "%open_from% %open_who%"
                  last:
                    slot: 1
                    page: 3
                    item:
                      material: STONE
                """);
        PlayerMock player = this.holder(menu, EquipmentSlot.HAND);
        rightClick(player, player.getInventory().getItemInMainHand());
        this.ticks(3L);
        assertEquals(2, view(player).getPage());
        assertEquals("ticket " + player.getWorld().getName(), PlainTextComponentSerializer.plainText().serialize(top(player).getItem(0).getItemMeta().displayName()));
    }

    @Test
    public void theHighestPriorityWinsBeforeTheName() throws IOException {
        String look = "size: 9\nname: \"Same\"\nopen-with-item:\n  item:\n    material: PAPER\n    name: \"Same look\"\n  priority: %d\nitems: {}\n";
        Menu first = this.load("opt_prio_a", look.formatted(0));
        Menu wanted = this.load("opt_prio_b", look.formatted(5));
        console();
        this.manager.getOpenItems().reload();
        assertFalse(console().contains("the same open-with-item"), "the owner chose");

        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(openItem(first).item().build(player));
        rightClick(player, player.getInventory().getItemInMainHand());
        assertTrue(this.opened(player, wanted));
    }

    @Test
    public void theMistakesAreReportedWithTheFile() throws IOException {
        console();
        Menu menu = this.menu("opt_bad", "clicks: [RIGTH, MIDDLE]\ntarget: blok\nhand: both\nactions: [RIGHT_CLICK_AIR]");
        String console = console("RIGTH");
        for (String expected : List.of("MIDDLE", "blok", "hand", "runtime_opt_bad.yml", "SHIFT_RIGHT", "entity", "off", "actions")) assertTrue(console.contains(expected), expected + " in " + console);
        assertEquals(ClickFilter.DEFAULT, openItem(menu).filter());

        this.load("opt_nothing", "size: 9\nname: \"Nothing\"\nopen-with-item:\n  clicks: [RIGHT]\nitems: {}\n");
        console("item-id");
    }

    @Test
    public void aCustomItemOpensTheMenu() throws IOException {
        this.customItem("opt_ticket", "");
        Menu menu = this.load("opt_item_id", "size: 9\nname: \"Ticket\"\nopen-with-item:\n  item-id: opt_ticket\nitems: {}\n");
        PlayerMock player = this.player();
        player.getInventory().clear();
        assertTrue(service().give(player, menu));
        ItemStack ticket = player.getInventory().getItem(0);
        assertEquals(Optional.of("opt_ticket"), plugin.getItemManager().getItemId(ticket));
        assertEquals(Optional.of(menu), service().find(ticket));
        assertTrue(isItemDenied(rightClick(player, ticket)));
        assertTrue(this.opened(player, menu));

        this.menu("opt_a_paper", "type: material");
        rightClick(player, ticket);
        assertTrue(this.opened(player, menu), "its id counts before the look of another menu");
        this.manager.deleteInventory(this.manager.findInventory("runtime_opt_a_paper").orElseThrow());

        assertFalse(isItemDenied(rightClick(player, openItemLook(player))), "the same look without the id");
        assertFalse(this.opened(player, menu));

        Menu again = this.written(menu, "opt_item_id_again");
        assertEquals("opt_ticket", openItem(again).itemId());
        assertNull(openItem(again).item());
    }

    private static ItemStack openItemLook(Player player) {
        ItemStack paper = new ItemStack(Material.PAPER);
        paper.editMeta(meta -> meta.displayName(net.kyori.adventure.text.Component.text("Ticket")));
        return paper;
    }

    @Test
    public void onClickAnswersBeforeTheMenu() throws IOException {
        this.customItem("opt_both", "mechanics:\n  on-click:\n    click-types: [LEFT]\n    actions:\n      - type: message\n        messages: [\"mechanic\"]");
        Menu menu = this.load("opt_with_mechanic", "size: 9\nname: \"Both\"\nopen-with-item:\n  item-id: opt_both\n  clicks: [LEFT, RIGHT]\nitems: {}\n");
        PlayerMock player = this.holder(menu, EquipmentSlot.HAND);
        messages(player);
        click(player, Action.LEFT_CLICK_AIR, player.getInventory().getItemInMainHand(), EquipmentSlot.HAND);
        assertTrue(messages(player).contains("mechanic"));
        assertFalse(this.opened(player, menu));
        rightClick(player, player.getInventory().getItemInMainHand());
        assertTrue(this.opened(player, menu));
    }

    @Test
    public void anUnknownCustomItemIsReported() throws IOException {
        Menu menu = this.load("opt_unknown_id", "size: 9\nname: \"Unknown\"\nopen-with-item:\n  item-id: opt_nobody\nitems: {}\n");
        console();
        this.manager.getOpenItems().reportCustomItems();
        String console = console("opt_nobody");
        assertTrue(console.contains(menu.key().asString()), console);
        PlayerMock player = this.player();
        assertNull(service().create(player, menu));
        assertFalse(service().give(player, menu));
    }

    @Test
    public void aPluginCanCancelTheUse() throws IOException {
        Menu menu = this.menu("opt_event", "");
        PlayerMock player = this.holder(menu, EquipmentSlot.OFF_HAND);
        ItemStack item = player.getInventory().getItemInOffHand();
        List<ClickItemUseEvent> uses = new ArrayList<>();
        Listener listener = new Listener() {
            @EventHandler
            public void onUse(ClickItemUseEvent event) {
                uses.add(event);
                event.setCancelled(true);
            }
        };
        server.getPluginManager().registerEvents(listener, plugin);
        try {
            assertTrue(isItemDenied(click(player, Action.RIGHT_CLICK_BLOCK, item, EquipmentSlot.OFF_HAND)), "the item is still not placed");
            assertFalse(this.opened(player, menu));
        } finally {
            HandlerList.unregisterAll(listener);
        }
        ClickItemUseEvent use = uses.getFirst();
        assertEquals(1, uses.size());
        assertSame(player, use.getPlayer());
        assertSame(menu, use.getMenu());
        assertNull(use.getItemId());
        assertSame(EquipmentSlot.OFF_HAND, use.getHand());
        assertSame(ClickType.RIGHT, use.getClick());
        assertSame(ClickTarget.BLOCK, use.getTarget());
        assertEquals(item, use.getItemStack());
    }

    @Test
    public void aMenuBuiltByAPluginOpensWithItsItem() throws IOException {
        Menu model = this.menu("opt_api_model", "");
        ClickItem clickItem = ClickItem.builder(openItem(model).item())
                .filter(ClickFilter.of(List.of(ClickType.LEFT), ClickTarget.AIR, ClickHand.MAIN)).page(2).data("from", "code").build();
        Menu menu = this.written(((ContainerMenu) model).toBuilder().openItem(clickItem).build(), "opt_api");
        this.manager.deleteInventory(model);
        assertEquals(List.of(Action.LEFT_CLICK_AIR), this.opening(menu, false));
        assertSame(service(), server.getServicesManager().load(ClickItemService.class));
    }
}
