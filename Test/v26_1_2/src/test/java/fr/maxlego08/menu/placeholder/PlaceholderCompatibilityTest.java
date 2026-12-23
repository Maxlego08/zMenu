package fr.maxlego08.menu.placeholder;

import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.CanvasStateService;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.pagination.PaginationManager;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderService;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderValue;
import fr.maxlego08.menu.api.variable.VariableRef;
import fr.maxlego08.menu.api.variable.VariableScope;
import fr.maxlego08.menu.common.utils.builder.TimerBuilder;
import fr.maxlego08.menu.runtime.MenuRuntimeTestBase;
import fr.maxlego08.menu.variables.ZVariableService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins what every {@code %zmenu_…%} placeholder gives today, through the three ways text reaches it: the text engine
 * ({@link TextService#render}), the PlaceholderAPI expansion ({@link DistantPlaceholder}) and the string path
 * ({@code MenuPlugin#parse}). The placeholder rewrite (docs/placeholders-rewrite-plan.md) must keep every value here;
 * the rows marked "throws" are the NullPointerExceptions it is allowed to turn into a value, and must be updated then.
 */
public class PlaceholderCompatibilityTest extends MenuRuntimeTestBase {

    /**
     * The engine's viewer is an audience: an offline player cannot be one, so it renders without a viewer.
     */
    private static String engine(@Nullable OfflinePlayer viewer, String key) {
        return TextService.render(TextService.text("%zmenu_" + key + "%"), new Placeholders(), viewer instanceof Player player ? player : null);
    }

    private static String expansion(@Nullable OfflinePlayer player, String key) {
        return new DistantPlaceholder(plugin).onRequest(player, key);
    }

    private static String string(@Nullable OfflinePlayer player, String key) {
        return plugin.parse(player, "%zmenu_" + key + "%");
    }

    /**
     * @return the checks that the three ways in give the same value for an online player; for an offline one, the
     * engine has no viewer and gives the value without a player
     */
    private static Executable same(OfflinePlayer player, String key, String expected) {
        return () -> assertAll(key,
                () -> assertEquals(player instanceof Player ? expected : engine(null, key), engine(player, key), "engine " + key),
                () -> assertNotEquals("%zmenu_" + key + "%", engine(player, key), "engine answers " + key),
                () -> assertEquals(expected, expansion(player, key), "expansion " + key),
                () -> assertEquals(expected, string(player, key), "string " + key));
    }

    /**
     * @return the checks that nothing answers the key: the expansion gives null and the text keeps the placeholder
     */
    private static Executable unresolved(OfflinePlayer player, String key) {
        String written = "%zmenu_" + key + "%";
        return () -> assertAll(key,
                () -> assertEquals(written, engine(player, key), "engine " + key),
                () -> assertNull(expansion(player, key), "expansion " + key),
                () -> assertEquals(written, string(player, key), "string " + key));
    }

    private static PlayerMock emptyPlayer() {
        PlayerMock player = server.addPlayer();
        player.getInventory().clear();
        return player;
    }

    private static OfflinePlayer offline() {
        PlayerMock player = server.addPlayer();
        UUID uniqueId = player.getUniqueId();
        player.disconnect();
        return server.getOfflinePlayer(uniqueId);
    }

    @Test
    public void theTestPlaceholderGivesItsColouredText() {
        PlayerMock player = this.player();
        assertAll(same(player, "test", "&ctest"));
    }

    /**
     * Blocks and chunks are rounded down, below zero too: -0.5 is in block -1, itself in chunk -1.
     */
    @Test
    public void thePositionOfThePlayer() {
        PlayerMock player = this.player();
        String world = player.getWorld().getName();
        player.setLocation(new Location(player.getWorld(), 100.9, 64.5, 15.99));
        assertAll(
                same(player, "player_x", "100"),
                same(player, "player_y", "64"),
                same(player, "player_z", "15"),
                same(player, "player_chunk_x", "6"),
                same(player, "player_chunk_z", "0"),
                same(player, "player_world", world));

        player.setLocation(new Location(player.getWorld(), -0.5, -60, -16.01));
        assertAll(
                same(player, "player_x", "-1"),
                same(player, "player_y", "-60"),
                same(player, "player_z", "-17"),
                same(player, "player_chunk_x", "-1"),
                same(player, "player_chunk_z", "-2"),
                same(player, "math_{zmenu_player_x}+10", "9.0"),
                unresolved(player, "player_xyz"));
    }

    @Test
    public void anOfflinePlayerHasNoPosition() {
        OfflinePlayer offline = offline();
        assertAll(
                same(offline, "player_x", "0"),
                same(offline, "player_y", "0"),
                same(offline, "player_z", "0"),
                same(offline, "player_chunk_x", "0"),
                same(offline, "player_chunk_z", "0"),
                same(offline, "player_world", ""));
    }

    @Test
    public void thePagesOfTheMenuShown() throws IOException {
        Menu menu = this.load("placeholder_pages", "size: 9\nname: \"Pages\"\nitems:\n  first:\n    slot: 0\n" + item("STONE")
                + "  second:\n    slot: 0\n    page: 2\n" + item("DIRT"));
        Menu other = this.load("placeholder_other", "size: 9\nname: \"Other\"\nitems: {}\n");
        PlayerMock player = this.player();

        assertAll(
                same(player, "player_page", "0"),
                same(player, "player_next_page", "1"),
                same(player, "player_previous_page", "0"),
                same(player, "player_max_page", "0"),
                same(player, "player_previous_inventories", "0"));

        this.open(player, menu, 2);
        assertAll(
                same(player, "player_page", "2"),
                same(player, "player_next_page", "3"),
                same(player, "player_previous_page", "1"),
                same(player, "player_max_page", "2"),
                same(player, "player_previous_inventories", "0"));

        this.manager.openFromCurrent(player, other, 1);
        this.ticks(2L);
        assertAll(same(player, "player_previous_inventories", "1"));
    }

    @Test
    public void namesWithoutATrailingUnderscoreAreStillPrefixes() throws IOException {
        Menu menu = this.load("placeholder_prefix", "size: 9\nname: \"Prefix\"\nitems: {}\n");
        PlayerMock player = this.player();
        this.open(player, menu);

        assertAll(
                same(player, "player_pageXYZ", "1"),
                same(player, "testanything", "&ctest"),
                unresolved(player, "nothing_answers_this"));
    }

    @Test
    public void thePagesOfAPaginationContext() {
        PlayerMock player = this.player();
        PaginationManager pagination = this.manager.getPaginationManager();
        pagination.setPage(player.getUniqueId(), "shop", 2);
        pagination.setMaxPage(player.getUniqueId(), "shop", 4);

        assertAll(
                same(player, "pagination_page_shop", "2"),
                same(player, "pagination_page_one_indexed_shop", "3"),
                same(player, "pagination_next_page_shop", "4"),
                same(player, "pagination_previous_page_shop", "1"),
                same(player, "pagination_max_page_shop", "5"),
                same(player, "pagination_max_page_shop:9", "10"),
                same(player, "pagination_page_unknown", "0"),
                same(player, "pagination_page_one_indexed_unknown", "1"),
                same(player, "pagination_next_page_unknown", "2"),
                same(player, "pagination_previous_page_unknown", "0"),
                same(player, "pagination_max_page_unknown", "1"),
                same(player, "pagination_max_page_unknown:3", "4"));
    }

    @Test
    public void mathExpressions() throws IOException {
        Menu menu = this.load("placeholder_math", "size: 9\nname: \"Math\"\nitems:\n  first:\n    slot: 0\n" + item("STONE")
                + "  second:\n    slot: 0\n    page: 3\n" + item("DIRT"));
        PlayerMock player = this.player();
        this.open(player, menu, 3);

        // formatted_math uses the decimal separator of the system's language
        Locale systemLocale = Locale.getDefault();
        Locale.setDefault(Locale.US);
        try {
            assertAll(
                    same(player, "math_1+2", "3.0"),
                    same(player, "math_10/4", "2.5"),
                    same(player, "math_{zmenu_player_page}*2", "6.0"),
                    same(player, "formatted_math_1500*2", "3000"),
                    same(player, "formatted_math_10/4", "2.5"));
        } finally {
            Locale.setDefault(systemLocale);
        }
    }

    @Test
    public void statistics() {
        PlayerMock player = this.player();
        player.setStatistic(Statistic.PLAY_ONE_MINUTE, 20 * 3600 * 2 + 20 * 90);

        assertAll(
                same(player, "statistic_hours_played", "2"),
                same(player, "statistic_time_played", TimerBuilder.getStringTime(3600 * 2 + 90)));
    }

    @Test
    public void globalPlaceholders() throws IOException {
        PlayerMock player = this.player();
        globalServerName();

        assertAll(
                same(player, "global_placeholders_server_name", "Lobby"),
                () -> assertNotNull(expansion(player, "global_placeholders_missing_key"), "a missing key gives the not found message"));
    }

    @Test
    public void timestamps() {
        PlayerMock player = this.player();
        ZoneId zone = ZoneId.systemDefault();
        String today = String.valueOf(LocalDate.now().atStartOfDay(zone).toEpochSecond());
        String tomorrow = String.valueOf(LocalDate.now().plusDays(1L).atStartOfDay(zone).toEpochSecond());
        long before = System.currentTimeMillis() / 1000;
        long now = Long.parseLong(expansion(player, "time_unix_timestamp"));
        long after = System.currentTimeMillis() / 1000;

        assertAll(
                () -> assertTrue(now >= before && now <= after, "now, in seconds"),
                same(player, "time_today_start_unix_timestamp", today),
                same(player, "time_next_day_unix_timestamp", tomorrow));
    }

    @Test
    public void theInventoryOfThePlayer() {
        PlayerMock player = emptyPlayer();
        player.getInventory().setItem(0, new ItemStack(Material.DIAMOND, 5));
        player.getInventory().setItem(7, new ItemStack(Material.DIAMOND, 3));
        player.getInventory().setItem(9, new ItemStack(Material.STONE, 1));

        assertAll(
                same(player, "player_empty_slots", "33"),
                same(player, "player_item_count_diamond", "8"),
                same(player, "player_item_count_DIAMOND", "8"),
                same(player, "player_item_count_gold_ingot", "0"),
                same(player, "player_item_count_not_a_material", "0"));
    }

    @Test
    public void theItemsOfThePlayer() throws IOException {
        Menu menu = this.load("placeholder_items", "size: 9\nname: \"Items\"\nitems:\n  first:\n    slot: 4\n" + item("EMERALD"));
        PlayerMock player = emptyPlayer();
        player.getInventory().setItem(0, new ItemStack(Material.DIAMOND_SWORD, 1));
        player.getInventory().setItem(1, new ItemStack(Material.DIAMOND, 12));
        player.getInventory().setHelmet(new ItemStack(Material.IRON_HELMET));
        this.open(player, menu);

        assertAll(
                same(player, "item_player:0_material", "DIAMOND_SWORD"),
                same(player, "item_player:1_amount", "12"),
                same(player, "item_player:0_dura", "0"),
                same(player, "item_player:0_max_dura", String.valueOf(Material.DIAMOND_SWORD.getMaxDurability())),
                same(player, "item_player:0_name", ""),
                same(player, "item_player:0_lore", ""),
                same(player, "item_player:0_unbreakable", "false"),
                same(player, "item_player:0_is_player_item", "true"),
                same(player, "item_player:0_is_zmenu_item", "false"),
                same(player, "item_armor:helmet_material", "IRON_HELMET"),
                same(player, "item_armor:boots_material", ""),
                same(player, "item_inventory:4_material", "EMERALD"),
                same(player, "item_inventory:4_is_zmenu_item", "true"),
                same(player, "item_player:5_material", ""),
                same(player, "item_player:0", "invalid placeholder"),
                same(player, "item_nowhere:0_material", ""));
    }

    @Test
    public void everyItemPropertyAnswers() {
        PlayerMock player = emptyPlayer();
        player.getInventory().setItem(0, new ItemStack(Material.DIAMOND_SWORD, 1));
        List<Executable> checks = new ArrayList<>();
        for (String property : List.of("is_player_item", "is_zmenu_item", "material", "amount", "dura", "max_dura", "name", "lore",
                "custommodeldata", "enchantments", "flags", "unbreakable", "potion_type", "potion_extended", "potion_upgraded",
                "custom_potion_effects", "banner_patterns", "firework_power", "firework_effects", "skull_owner", "leather_color",
                "book_title", "book_author", "book_pages", "stored_enchantments", "armor_trim")) {
            String key = "item_player:0_" + property;
            checks.add(() -> {
                String value = expansion(player, key);
                assertNotNull(value, key);
                assertTrue(!value.equals("exception"), key + " gave " + value);
                assertEquals(value, string(player, key), key);
            });
        }
        assertAll(checks);
    }

    @Test
    public void variablesOfTheThreeScopes() {
        PlayerMock player = this.player();
        ZVariableService variables = plugin.getVariableService();
        UUID uniqueId = player.getUniqueId();
        variables.set(VariableRef.player(uniqueId, "coins"), "42", 0L);
        variables.set(VariableRef.server(variables.ownerOf(VariableScope.SERVER, null), "motd"), "hello", 0L);
        variables.set(VariableRef.global("event"), "on", System.currentTimeMillis() + 3_600_000L);

        List<Executable> checks = new ArrayList<>(List.of(
                same(player, "player_value_coins", "42"),
                same(player, "player_key_exist_coins", "true"),
                same(player, "player_key_exist_missing", "false"),
                same(player, "player_is_expired_coins", "false"),
                same(player, "player_is_expired_missing", "true"),
                same(player, "player_expire_coins", "0"),
                same(player, "player_value_missing", "Key 'missing' doesn't exist for this player"),
                same(player, "server_value_motd", "hello"),
                same(player, "server_key_exist_motd", "true"),
                same(player, "global_value_event", "on"),
                same(player, "global_key_exist_event", "true"),
                same(player, "global_is_expired_event", "false")));
        checks.add(() -> assertNotNull(expansion(player, "player_expire_format_coins"), "never expires: the never message"));
        checks.add(() -> assertNotNull(expansion(player, "global_expire_format_event"), "the time left"));
        checks.add(() -> assertTrue(Long.parseLong(expansion(player, "global_expire_event")) > System.currentTimeMillis(), "epoch millis"));
        assertAll(checks);
    }

    @Test
    public void commandArguments() {
        PlayerMock player = this.player();
        plugin.getCommandManager().setPlayerArgument(player, "target", "Steve");

        assertAll(
                same(player, "argument_target", "Steve"),
                unresolved(player, "argument_missing"));
    }

    @Test
    public void anArgumentIsPlainAndAnItemNameAComponent() {
        PlayerMock player = emptyPlayer();
        ItemStack sword = new ItemStack(Material.DIAMOND_SWORD);
        ItemMeta meta = sword.getItemMeta();
        meta.displayName(Component.text("Sword", NamedTextColor.AQUA));
        sword.setItemMeta(meta);
        player.getInventory().setItem(0, sword);
        plugin.getCommandManager().setPlayerArgument(player, "reason", "<red>typed");
        PlaceholderService service = plugin.getInventoryManager().getPlaceholderService();

        assertAll(
                () -> assertInstanceOf(PlaceholderValue.Plain.class, service.resolve("argument_reason", player)),
                () -> assertEquals("<red>typed", expansion(player, "argument_reason")),
                () -> assertInstanceOf(PlaceholderValue.ComponentValue.class, service.resolve("item_player:0_name", player)),
                () -> assertEquals("§bSword", expansion(player, "item_player:0_name")));
    }

    @Test
    public void theEngineShowsAnArgumentAsTypedAndAnItemNameAsItIs() {
        PlayerMock player = emptyPlayer();
        ItemStack sword = new ItemStack(Material.DIAMOND_SWORD);
        ItemMeta meta = sword.getItemMeta();
        meta.displayName(Component.text("Sword", NamedTextColor.AQUA));
        sword.setItemMeta(meta);
        player.getInventory().setItem(0, sword);
        plugin.getCommandManager().setPlayerArgument(player, "reason", "<red>typed &ahere");

        Component argument = TextService.compileItemLine("Reason: %zmenu_argument_reason%").render(new Placeholders().values(), player);
        Component name = TextService.compileItemLine("%zmenu_item_player:0_name%").render(new Placeholders().values(), player);
        Component formatted = TextService.compileItemLine("%zmenu_test%").render(new Placeholders().values(), player);

        assertAll(
                () -> assertEquals("Reason: <red>typed &ahere", PlainTextComponentSerializer.plainText().serialize(argument)),
                () -> assertTrue(argument.children().stream().allMatch(child -> child.color() == null), "no colour from what the player typed"),
                () -> assertEquals("Sword", PlainTextComponentSerializer.plainText().serialize(name)),
                () -> assertTrue(containsColor(name, NamedTextColor.AQUA), "the item's own colour"),
                () -> assertEquals("test", PlainTextComponentSerializer.plainText().serialize(formatted)),
                () -> assertTrue(containsColor(formatted, NamedTextColor.RED), "a text value is still formatted"));
    }

    private static boolean containsColor(Component component, NamedTextColor color) {
        if (color.equals(component.color())) return true;
        return component.children().stream().anyMatch(child -> containsColor(child, color));
    }

    @Test
    public void aPercentTypedByAPlayerIsShownAsTyped() {
        PlayerMock player = this.player();
        Placeholders placeholders = new Placeholders();
        placeholders.registerRaw("typed", "%zmenu_test% and 100%");

        Component engine = TextService.compileItemLine("said %typed%").render(placeholders.values(), player);

        assertAll(
                () -> assertEquals("say %zmenu_test% and 100%", plugin.parse(player, placeholders.parse("say %typed%")), "string path: the value is hidden from the placeholders"),
                () -> assertEquals("said %zmenu_test% and 100%", PlainTextComponentSerializer.plainText().serialize(engine), "engine: a raw value is never read"),
                () -> assertEquals("&ctest", plugin.parse(player, "%zmenu_test%"), "a placeholder written in the configuration still works"));
    }

    @Test
    public void canvasStates() {
        CanvasManager canvasManager = plugin.getCanvasManager();
        assertNotNull(canvasManager, "dialogs and canvases are supported on this server");
        PlayerMock player = this.player();
        CanvasStateService states = canvasManager.getStateService();
        states.set(player.getUniqueId(), "shop", "tab", "weapons", CanvasStateService.Keep.SESSION);

        assertAll(
                same(player, "canvas_shop:tab", "weapons"),
                same(player, "canvas_shop:missing", ""),
                same(player, "canvas_noseparator", ""));
    }

    @Test
    public void withoutAPlayer() throws IOException {
        globalServerName();
        List<Executable> checks = new ArrayList<>();
        Map<String, String> withoutPlayer = new LinkedHashMap<>();
        withoutPlayer.put("player_page", "0");
        withoutPlayer.put("player_next_page", "1");
        withoutPlayer.put("player_previous_page", "0");
        withoutPlayer.put("player_max_page", "0");
        withoutPlayer.put("player_previous_inventories", "0");
        withoutPlayer.put("pagination_page_shop", "0");
        withoutPlayer.put("pagination_page_one_indexed_shop", "1");
        withoutPlayer.put("pagination_next_page_shop", "2");
        withoutPlayer.put("pagination_previous_page_shop", "0");
        withoutPlayer.put("pagination_max_page_shop", "1");
        withoutPlayer.put("pagination_max_page_shop:4", "5");
        withoutPlayer.put("statistic_hours_played", "0");
        withoutPlayer.put("player_empty_slots", "0");
        withoutPlayer.put("player_item_count_diamond", "0");
        withoutPlayer.put("item_player:0_material", "");
        withoutPlayer.put("canvas_shop:tab", "");
        withoutPlayer.forEach((key, value) -> checks.add(() -> assertEquals(value, expansion(null, key), key + " without a player")));
        checks.add(() -> assertEquals(TimerBuilder.getStringTime(0), expansion(null, "statistic_time_played")));
        checks.add(() -> assertNull(expansion(null, "argument_target"), "an argument has no value without a player"));
        checks.add(() -> assertEquals("&ctest", expansion(null, "test")));
        checks.add(() -> assertEquals("3.0", expansion(null, "math_1+2")));
        checks.add(() -> assertEquals("Lobby", expansion(null, "global_placeholders_server_name")));
        checks.add(() -> assertNotNull(expansion(null, "time_unix_timestamp")));
        checks.add(() -> assertEquals("false", expansion(null, "player_key_exist_coins")));
        checks.add(() -> assertEquals("true", expansion(null, "player_is_expired_coins")));
        checks.add(() -> assertEquals("Key 'coins' doesn't exist for this player", expansion(null, "player_value_coins")));
        checks.add(() -> assertEquals("&ctest", engine(null, "test"), "the engine answers without a viewer"));
        assertAll(checks);
    }

    private static void globalServerName() throws IOException {
        File file = new File(plugin.getDataFolder(), "global-placeholders.yml");
        String content = file.exists() ? Files.readString(file.toPath()) : "";
        if (!content.contains("server_name:")) Files.writeString(file.toPath(), content + "\nserver_name: Lobby\n");
        plugin.loadGlobalPlaceholders();
    }

    @Test
    public void anOfflinePlayer() {
        OfflinePlayer player = offline();

        assertAll(
                same(player, "player_page", "0"),
                same(player, "player_previous_inventories", "0"),
                same(player, "player_empty_slots", "0"),
                same(player, "player_item_count_diamond", "0"),
                same(player, "item_player:0_material", ""),
                same(player, "pagination_page_shop", "0"),
                same(player, "test", "&ctest"),
                unresolved(player, "argument_target"));
    }
}
