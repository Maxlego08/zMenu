package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.action.data.ActionPlayerDataType;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.storage.spi.VariableMutation;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.variable.Variable;
import fr.maxlego08.menu.api.variable.VariableRef;
import fr.maxlego08.menu.api.variable.VariableScope;
import fr.maxlego08.menu.loader.deluxemenu.DeluxeMenusConverter;
import fr.maxlego08.menu.requirement.ZActionPlayerData;
import fr.maxlego08.menu.requirement.permissible.InvalidPermissible;
import fr.maxlego08.menu.storage.ZStorageManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@code data} requirement, the {@code TOGGLE} data action, and the DeluxeMenus meta converted to both.
 */
public class DataRequirementTest extends MenuRuntimeTestBase {

    private static Permissible requirement(Object... options) {
        Map<String, Object> map = new HashMap<>(Map.of("type", "data"));
        for (int index = 0; index < options.length; index += 2) map.put((String) options[index], options[index + 1]);
        return plugin.getButtonManager().loadPermissible(List.of(map), "requirements", new File("test.yml")).getFirst();
    }

    private boolean passes(PlayerMock player, Permissible permissible) {
        Placeholders placeholders = new Placeholders();
        placeholders.register("name", "coins");
        return permissible.hasPermission(this.manager.context(player, null, placeholders, MenuTrigger.OTHER));
    }

    private static void set(PlayerMock player, String key, String value) {
        plugin.getVariableService().set(VariableRef.player(player.getUniqueId(), key), value, 0);
    }

    private static String get(VariableRef ref) {
        return plugin.getVariableService().getCached(ref).map(Variable::text).orElse(null);
    }

    private static void toggle(PlayerMock player, String key, String seconds, VariableScope scope) {
        new ZActionPlayerData(plugin, key, ActionPlayerDataType.TOGGLE, true, seconds, false, scope).execute(player, new Placeholders());
    }

    @Test
    public void withoutAValueTheDataOnlyHasToExist() {
        PlayerMock player = this.player();
        Permissible exists = requirement("key", "coins");
        assertFalse(this.passes(player, exists));
        assertTrue(this.passes(player, requirement("key", "coins", "negate", true)));

        set(player, "coins", "0");
        assertTrue(this.passes(player, exists));
        assertTrue(this.passes(player, requirement("key", "%name%")), "the key is read with its placeholders");
        assertFalse(this.passes(player, requirement("key", "coins", "negate", true)));
    }

    @Test
    public void aValueIsComparedAsItIsStored() {
        PlayerMock player = this.player();
        set(player, "notifications", "true");
        set(player, "coins", "5.0");

        assertTrue(this.passes(player, requirement("key", "notifications", "value", true)));
        assertTrue(this.passes(player, requirement("key", "notifications", "value", "true")));
        assertFalse(this.passes(player, requirement("key", "notifications", "value", "TRUE")));
        assertTrue(this.passes(player, requirement("key", "notifications", "value", "TRUE", "action", "s==")));
        assertTrue(this.passes(player, requirement("key", "coins", "value", "5.0")));
        assertTrue(this.passes(player, requirement("key", "coins", "value", 5)));
        assertTrue(this.passes(player, requirement("key", "coins", "value", 4, "action", "SUPERIOR")));
        assertFalse(this.passes(player, requirement("key", "coins", "value", 6, "action", ">=")));
        assertFalse(this.passes(player, requirement("key", "missing", "value", 0, "action", ">=")));
    }

    @Test
    public void anExpiredValueIsMissing() throws InterruptedException {
        PlayerMock player = this.player();
        plugin.getVariableService().set(VariableRef.player(player.getUniqueId(), "boost"), "true", Duration.ofMillis(20));
        Thread.sleep(60);
        assertFalse(this.passes(player, requirement("key", "boost")));
        assertFalse(this.passes(player, requirement("key", "boost", "value", "true")));
    }

    @Test
    public void theScopeAndTheTargetChooseTheOwner() {
        PlayerMock player = this.player();
        PlayerMock other = this.player();
        set(other, "rank", "vip");
        plugin.getVariableService().set(VariableRef.global("event"), "open", 0);

        assertFalse(this.passes(player, requirement("key", "rank", "value", "vip")));
        assertTrue(this.passes(player, requirement("key", "rank", "value", "vip", "target", other.getUniqueId().toString())));
        assertTrue(this.passes(player, requirement("key", "event", "value", "open", "scope", "global")));
        assertFalse(this.passes(player, requirement("key", "event", "value", "open")));
    }

    @Test
    public void aPlayerNotReadYetFailsOnceThenIsRead() {
        PlayerMock player = this.player();
        UUID offline = UUID.randomUUID();
        VariableRef ref = VariableRef.player(offline, "rank");
        ((ZStorageManager) plugin.getStorageManager()).getProvider().variables().apply(List.of(new VariableMutation.Set(Variable.of(ref, "vip", 0)))).join();

        assertFalse(this.passes(player, requirement("key", "other", "negate", true, "target", offline.toString())), "unknown values never pass, even negated");
        plugin.getVariableService().get(ref).join();
        assertTrue(this.passes(player, requirement("key", "rank", "value", "vip", "target", offline.toString())));
        assertTrue(this.passes(player, requirement("key", "other", "negate", true, "target", offline.toString())));
    }

    @Test
    public void anUnreadableRequirementDenies() {
        assertInstanceOf(InvalidPermissible.class, requirement("value", "true"));
        assertInstanceOf(InvalidPermissible.class, requirement("key", "coins", "action", ">="));
        assertInstanceOf(InvalidPermissible.class, requirement("key", "coins", "value", 1, "action", "unknown"));
    }

    @Test
    public void toggleSwitchesBetweenTrueAndFalse() {
        PlayerMock player = this.player();
        VariableRef ref = VariableRef.player(player.getUniqueId(), "notifications");

        toggle(player, "notifications", "0", VariableScope.PLAYER);
        assertEquals("true", get(ref), "a missing value becomes true");
        toggle(player, "notifications", "0", VariableScope.PLAYER);
        assertEquals("false", get(ref));
        toggle(player, "notifications", "0", VariableScope.PLAYER);
        assertEquals("true", get(ref));

        toggle(player, "maintenance", "0", VariableScope.GLOBAL);
        assertEquals("true", get(VariableRef.global("maintenance")));
        assertNull(get(VariableRef.player(player.getUniqueId(), "maintenance")));
    }

    @Test
    public void toggleLeavesOtherValuesAndKeepsTheExpiry() {
        PlayerMock player = this.player();
        set(player, "coins", "12");
        toggle(player, "coins", "0", VariableScope.PLAYER);
        assertEquals("12", get(VariableRef.player(player.getUniqueId(), "coins")));

        VariableRef ref = VariableRef.player(player.getUniqueId(), "boost");
        toggle(player, "boost", "3600", VariableScope.PLAYER);
        long expiresAt = plugin.getVariableService().getCached(ref).orElseThrow().expiresAt();
        assertTrue(expiresAt > System.currentTimeMillis());
        toggle(player, "boost", "0", VariableScope.PLAYER);
        assertEquals(expiresAt, plugin.getVariableService().getCached(ref).orElseThrow().expiresAt());
    }

    @Test
    public void aMenuShowsAButtonForAValueItsActionToggles() throws IOException {
        PlayerMock player = this.player();
        var menu = this.load("data_toggle", """
                size: 9
                name: "Data"
                items:
                  toggle:
                    slot: 0
                    item:
                      material: LIME_DYE
                    view-requirement:
                      requirements:
                        - type: data
                          key: menu_toggle
                          value: true
                    actions:
                      - type: data
                        action: TOGGLE
                        key: menu_toggle
                      - type: refresh
                    else:
                      slot: 0
                      item:
                        material: GRAY_DYE
                      actions:
                        - type: data
                          action: TOGGLE
                          key: menu_toggle
                        - type: refresh
                """);
        this.open(player, menu);
        assertEquals("GRAY_DYE", top(player).getItem(0).getType().name());
        this.click(player, 0);
        assertEquals("LIME_DYE", top(player).getItem(0).getType().name());
        this.click(player, 0);
        assertEquals("GRAY_DYE", top(player).getItem(0).getType().name());
    }

    private DeluxeMenusConverter.Result convert(String name, String yaml) throws IOException {
        DeluxeMenusConverter.Result result = this.tryConvert(name, yaml);
        assertTrue(result.isSuccess(), result.error());
        return result;
    }

    private DeluxeMenusConverter.Result tryConvert(String name, String yaml) throws IOException {
        DeluxeMenusConverter converter = new DeluxeMenusConverter(plugin);
        File source = new File(converter.getSourceFolder(), name + ".yml");
        source.getParentFile().mkdirs();
        Files.writeString(source.toPath(), yaml);
        return converter.convert(source);
    }

    private static Map<String, Map<?, ?>> dataEntries(File file) {
        Map<String, Map<?, ?>> entries = new HashMap<>();
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);
        for (String path : configuration.getKeys(true)) {
            if (!configuration.isList(path)) continue;
            for (Map<?, ?> entry : configuration.getMapList(path)) {
                if ("data".equals(entry.get("type"))) entries.put(String.valueOf(entry.get("key")), entry);
            }
        }
        return entries;
    }

    @Test
    public void deluxeMenusMetaBecomesData() throws IOException {
        DeluxeMenusConverter.Result result = this.convert("meta_convert", """
                menu_title: 'Meta'
                size: 9
                items:
                  a:
                    material: STONE
                    slot: 0
                    view_requirement:
                      requirements:
                        text:
                          type: has meta
                          key: Rank
                          meta_type: STRING
                          value: VIP
                        number:
                          type: '!has meta'
                          key: deluxemenus:Points
                          meta_type: LONG
                          value: '10'
                    click_commands:
                      - '[meta] set Name_%player_name% STRING hello big world'
                      - '[meta] add kills INTEGER 5'
                      - '[meta] subtract lives LONG 1'
                      - '[meta] remove old STRING'
                      - '[meta] switch otherplugin:flag'
                """);

        Map<String, Map<?, ?>> entries = dataEntries(result.inventoryFile());
        assertEquals(Map.of("type", "data", "key", "rank", "action", "EQUALSIGNORECASE_STRING", "value", "VIP"), entries.get("rank"));
        assertEquals(Map.of("type", "data", "key", "points", "action", "SUPERIOR_OR_EQUAL", "value", "10", "negate", true), entries.get("points"));
        assertNull(entries.get("name_%player_name%").get("action"), "SET is the default");
        assertEquals("hello big world", entries.get("name_%player_name%").get("value"));
        assertEquals("ADD", entries.get("kills").get("action"));
        assertEquals("SUBTRACT", entries.get("lives").get("action"));
        assertEquals("REMOVE", entries.get("old").get("action"));
        assertEquals("TOGGLE", entries.get("otherplugin:flag").get("action"));
        assertEquals(1, result.warnings().size(), result.warnings().toString());
        assertTrue(result.warnings().getFirst().contains("not copied"));
    }

    @Test
    public void metaDeluxeMenusCannotReadIsReported() throws IOException {
        DeluxeMenusConverter.Result result = this.convert("meta_invalid", """
                menu_title: 'Meta'
                size: 9
                items:
                  a:
                    material: STONE
                    slot: 0
                    click_commands:
                      - '[meta] add name STRING 5'
                      - '[meta] set flag BOOLEAN maybe'
                      - '[meta] set coins LONG'
                      - '[meta] erase coins LONG'
                      - '[close]'
                """);

        assertEquals(Map.of(), dataEntries(result.inventoryFile()));
        assertEquals(4, result.warnings().size(), result.warnings().toString());
        assertTrue(result.warnings().stream().allMatch(warning -> warning.contains("DeluxeMenus ignores it")));
    }

    @Test
    public void aMetaRequirementWithoutATypeRefusesTheMenu() throws IOException {
        DeluxeMenusConverter.Result result = this.tryConvert("meta_untyped", """
                menu_title: 'Meta'
                size: 9
                items:
                  a:
                    material: STONE
                    slot: 0
                    view_requirement:
                      requirements:
                        text:
                          type: has meta
                          key: rank
                          value: VIP
                """);

        assertFalse(result.isSuccess());
        assertTrue(result.warnings().getFirst().contains("it always denies"));
    }
}
