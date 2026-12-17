package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.event.MenuItemRemovedEvent;
import fr.maxlego08.menu.api.item.dupe.RemovalSource;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.dupe.DupeAlertService;
import fr.maxlego08.menu.requirement.actions.DiscordAction;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code anti-dupe-actions}: zMenu actions run when a player uses or moves a menu item outside its menu.
 */
public class AntiDupeActionsTest extends MenuRuntimeTestBase {

    private static final List<Map<String, String>> RUNS = new ArrayList<>();
    private static final String[] KEYS = {"player", "item_name", "material", "amount", "source", "menu", "count", "world"};

    private final List<Listener> listeners = new ArrayList<>();
    private int cooldown;

    private DupeAlertService alerts() {
        return plugin.getDupeAlertService();
    }

    @BeforeEach
    public void configure() {
        if (!this.manager.getRegistries().registry(Registries.ACTION).contains(RecordingLoader.KEY)) {
            this.manager.getRegistries().writable(Registries.ACTION).register("test", new RecordingLoader());
        }
        this.cooldown = Configuration.antiDupeActionsCooldown;
        Configuration.antiDupeActionsCooldown = 0;
        plugin.getConfig().set("anti-dupe-actions", List.of(Map.of("type", "test_record")));
        this.alerts().load();
        RUNS.clear();
    }

    @AfterEach
    public void reset() {
        Configuration.antiDupeActionsCooldown = this.cooldown;
        plugin.getConfig().set("anti-dupe-actions", List.of());
        plugin.getConfig().set("enable-anti-dupe-discord-notification", null);
        plugin.getConfig().set("anti-dupe-discord-webhook-url", null);
        plugin.getConfig().set("anti-dupe-message", null);
        this.alerts().load();
        this.listeners.forEach(HandlerList::unregisterAll);
        this.listeners.clear();
        RUNS.clear();
    }

    private static ItemStack stale() {
        return plugin.getDupeManager().protectItem(new ItemStack(Material.GOLD_INGOT, 3), 424242);
    }

    private PlayerMock emptyPlayer() {
        PlayerMock player = this.player();
        player.getInventory().clear();
        return player;
    }

    private Menu withButton(String name) throws IOException {
        Menu menu = this.load(name, "size: 9\nname: \"" + name + "\"\nitems:\n  hand:\n    slot: 0\n" + item("GOLD_INGOT"));
        for (Button button : ((ContainerMenu) menu).getButtons()) button.setPlayerInventory(true);
        return menu;
    }

    private void swap(PlayerMock player) {
        ItemStack main = player.getInventory().getItemInMainHand();
        server.getPluginManager().callEvent(new PlayerSwapHandItemsEvent(player, player.getInventory().getItemInOffHand(), main));
    }

    @Test
    public void droppingAStaleItemRunsTheActionsOnce() {
        PlayerMock player = this.emptyPlayer();
        Item dropped = player.getWorld().dropItem(player.getLocation(), stale());

        server.getPluginManager().callEvent(new PlayerDropItemEvent(player, dropped));

        assertEquals(1, RUNS.size());
        Map<String, String> run = RUNS.getFirst();
        assertEquals(player.getName(), run.get("player"));
        assertEquals("drop", run.get("source"));
        assertEquals("gold_ingot", run.get("material"));
        assertEquals("gold ingot", run.get("item_name"));
        assertEquals("3", run.get("amount"));
        assertEquals("1", run.get("count"));
        assertTrue(dropped.isDead(), "the dropped item is removed");
    }

    @Test
    public void swappingAStaleItemRunsTheActions() {
        PlayerMock player = this.emptyPlayer();
        player.getInventory().setItemInMainHand(stale());

        this.swap(player);

        assertEquals(1, RUNS.size());
        assertEquals("swap", RUNS.getFirst().get("source"));
        assertTrue(player.getInventory().getItemInMainHand().isEmpty(), "the item is removed");
    }

    @Test
    public void usingAStaleItemRunsTheActions() {
        PlayerMock player = this.emptyPlayer();
        ItemStack item = stale();
        player.getInventory().setItemInMainHand(item);

        server.getPluginManager().callEvent(new PlayerInteractEvent(player, org.bukkit.event.block.Action.RIGHT_CLICK_AIR, item, null, BlockFace.SELF, EquipmentSlot.HAND));

        assertEquals(1, RUNS.size());
        assertEquals("interact", RUNS.getFirst().get("source"));
    }

    @Test
    public void aButtonOfTheOpenMenuIsOnlyCancelled() throws IOException {
        Menu menu = this.withButton("antidupe_live");
        PlayerMock player = this.emptyPlayer();
        this.open(player, menu);
        player.getInventory().setHeldItemSlot(0);

        this.swap(player);

        assertEquals(0, RUNS.size());
        assertEquals(Material.GOLD_INGOT, player.getInventory().getItem(0).getType(), "the button stays");
    }

    @Test
    public void zMenuCleaningItsOwnItemsRunsNothing() throws IOException {
        Menu menu = this.withButton("antidupe_cleanup");
        PlayerMock player = this.emptyPlayer();
        this.open(player, menu);
        PlayerMock rejoined = new PlayerMock(server, "AntiDupeCrash", UUID.randomUUID());
        rejoined.getInventory().setContents(player.getInventory().getContents().clone());

        this.leave(player);
        server.addPlayer(rejoined);
        this.ticks(3L);

        assertEquals(0, RUNS.size());
        assertTrue(rejoined.getInventory().getItem(0) == null || rejoined.getInventory().getItem(0).isEmpty(), "the leftover is removed on join");
    }

    @Test
    public void theMenuAnItemComesFromIsKnown() throws IOException {
        Menu menu = this.withButton("antidupe_menu");
        PlayerMock player = this.emptyPlayer();
        this.open(player, menu);
        ItemStack escaped = player.getInventory().getItem(0).clone();
        this.leave(player);
        player.getInventory().setItemInMainHand(escaped);

        this.swap(player);

        assertEquals(1, RUNS.size());
        assertEquals(menu.key().asString(), RUNS.getFirst().get("menu"));
    }

    @Test
    public void removalsDuringTheCooldownAreAddedUpInOneMoreRun() {
        Configuration.antiDupeActionsCooldown = 1;
        PlayerMock player = this.emptyPlayer();

        for (int index = 0; index < 3; index++) {
            player.getInventory().setItemInMainHand(stale());
            this.swap(player);
        }
        assertEquals(1, RUNS.size(), "the first removal runs at once, the others wait");
        assertEquals("1", RUNS.getFirst().get("count"));

        this.ticks(25L);

        assertEquals(2, RUNS.size());
        assertEquals("2", RUNS.get(1).get("count"));
    }

    @Test
    public void aPlayerWithTheBypassPermissionRunsNothingButTheItemIsRemoved() {
        PlayerMock player = this.emptyPlayer();
        player.addAttachment(plugin, DupeAlertService.BYPASS_PERMISSION, true);
        player.getInventory().setItemInMainHand(stale());

        this.swap(player);

        assertEquals(0, RUNS.size());
        assertTrue(player.getInventory().getItemInMainHand().isEmpty());
    }

    @Test
    public void cancellingTheEventSkipsTheActions() {
        List<MenuItemRemovedEvent> events = new ArrayList<>();
        Listener listener = new Listener() {
            @EventHandler
            public void onRemoved(MenuItemRemovedEvent event) {
                events.add(event);
                event.setCancelled(true);
            }
        };
        this.listeners.add(listener);
        server.getPluginManager().registerEvents(listener, plugin);
        PlayerMock player = this.emptyPlayer();
        player.getInventory().setItemInMainHand(stale());

        this.swap(player);

        assertEquals(1, events.size());
        assertEquals(RemovalSource.SWAP, events.getFirst().getSource());
        assertEquals(Material.GOLD_INGOT, events.getFirst().getItemStack().getType());
        assertEquals(0, RUNS.size());
        assertTrue(player.getInventory().getItemInMainHand().isEmpty(), "the item is removed anyway");
    }

    @Test
    public void theOldDiscordSettingsBecomeADiscordAction() {
        plugin.getConfig().set("anti-dupe-actions", List.of());
        plugin.getConfig().set("enable-anti-dupe-discord-notification", true);
        plugin.getConfig().set("anti-dupe-discord-webhook-url", "https://discord.com/api/webhooks/1/token");
        plugin.getConfig().set("anti-dupe-message", "%player% used %itemname%");

        this.alerts().load();

        assertEquals(1, this.alerts().getActions().size());
        assertInstanceOf(DiscordAction.class, this.alerts().getActions().getFirst());
    }

    @Test
    public void theOldDiscordSettingsWithoutARealWebhookDoNothing() {
        plugin.getConfig().set("anti-dupe-actions", List.of());
        plugin.getConfig().set("enable-anti-dupe-discord-notification", true);
        plugin.getConfig().set("anti-dupe-discord-webhook-url", "https://discord.com/api/webhooks/<your discord webhook url>");

        this.alerts().load();

        assertTrue(this.alerts().getActions().isEmpty());
    }

    /**
     * {@code type: test_record}: records the placeholders it runs with.
     */
    private static final class RecordingLoader extends ActionLoader {

        private static final net.kyori.adventure.key.Key KEY = fr.maxlego08.menu.api.ZMenuKeys.key("test_record");

        private RecordingLoader() {
            super("test_record");
        }

        @Override
        public Action load(@NotNull String path, @NotNull TypedMapAccessor accessor, @NotNull File file) {
            return new Action() {
                @Override
                protected void execute(@NotNull MenuContext context) {
                    assertEquals(MenuTrigger.ANTI_DUPE, context.trigger());
                    Map<String, String> run = new LinkedHashMap<>();
                    for (String key : KEYS) run.put(key, context.placeholders().get(key));
                    RUNS.add(run);
                }
            };
        }
    }
}
