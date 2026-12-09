package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsSchema;
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@code settings} section of a menu: zMenu's settings at its root, an addon's under the name of its plugin.
 */
public class MenuSettingsRuntimeTest extends MenuRuntimeTestBase {

    private static final Setting<Integer> MAX_CLAIMS = Setting.integer("max-claims").defaultValue(3).min(0).menuOverridable().build();
    private static final SettingsSchema ADDON_SCHEMA = SettingsSchema.builder("main").settings(MAX_CLAIMS).build();

    @Test
    public void aViewReadsTheValuesOfItsMenuElseTheServers() throws IOException {
        Menu menu = this.load("settings_view", """
                name: "Settings"
                size: 9
                settings:
                  enforce-click-types: false
                  skip-close-actions-on-inventory-switch: [ "message" ]
                items: {}
                """);
        PlayerMock player = this.player();
        this.open(player, menu);

        assertFalse(view(player).setting(ZMenuSettings.ENFORCE_CLICK_TYPES));
        assertEquals(List.of("message"), view(player).setting(ZMenuSettings.SKIP_CLOSE_ACTIONS));
        assertTrue(view(player).setting(ZMenuSettings.CLOSE_ON_DAMAGE));
    }

    @Test
    public void aWrongSettingFailsTheMenu() {
        assertThrows(IllegalStateException.class, () -> this.load("settings_wrong", """
                name: "Settings"
                size: 9
                settings:
                  enable-anti-dupe: false
                items: {}
                """));
    }

    @Test
    public void theOldClickLimiterKeyTurnsThePacketLimiterOff() throws IOException {
        ContainerMenu menu = (ContainerMenu) this.load("settings_legacy_limiter", """
                name: "Settings"
                size: 9
                click-limiter-enabled: false
                items: {}
                """);

        assertEquals(Optional.of(false), menu.getSettings().get(ZMenuSettings.PACKET_CLICK_LIMITER));
    }

    @Test
    public void aMenuWaitsForTheSettingsOfItsAddonAndWritesThemBack() throws Exception {
        File file = this.write("settings_addon", """
                name: "Settings"
                size: 9
                settings:
                  close-on-move: false
                  settingsaddon:
                    max-claims: 9
                items: {}
                """);
        var key = ZMenuKeys.fileKey(ZMenuKeys.NAMESPACE, "runtime_settings_addon");
        assertNull(this.manager.loadInventory(plugin, file));
        assertTrue(this.manager.getInventory(key).isEmpty(), "the menu waits for the addon");

        Plugin addon = MockBukkit.createMockPlugin("SettingsAddon");
        Settings settings = plugin.getSettingsService().register(addon, ADDON_SCHEMA);
        try {
            Menu menu = this.manager.getInventory(key).orElseThrow();
            PlayerMock player = this.player();
            this.open(player, menu);

            assertEquals(9, view(player).setting(MAX_CLAIMS));
            assertFalse(view(player).setting(ZMenuSettings.CLOSE_ON_MOVE));

            YamlConfiguration written = new YamlConfiguration();
            menu.serialize(written);
            assertEquals(9, written.getInt("settings.settingsaddon.max-claims"));
            assertFalse(written.getBoolean("settings.close-on-move", true));

            Menu plain = this.load("settings_addon_plain", """
                    name: "Plain"
                    size: 9
                    items: {}
                    """);
            this.open(player, plain);
            assertEquals(settings.get(MAX_CLAIMS), view(player).setting(MAX_CLAIMS));
        } finally {
            server.getPluginManager().disablePlugin(addon);
        }
    }

    private Menu clickMenu(String name, long cooldown) throws IOException {
        return this.load(name, "name: \"" + name + "\"\nsize: 9\n"
                + "settings:\n  enable-cooldown-click: true\n  cooldown-click-milliseconds: " + cooldown + "\n"
                + "items:\n  button:\n    slot: 0\n" + item("STONE")
                + "    actions:\n      - type: message\n        messages: [\"clicked " + name + "\"]\n");
    }

    private boolean clicked(PlayerMock player, String name) {
        this.click(player, 0);
        return messages(player).stream().anyMatch(message -> message.contains("clicked " + name));
    }

    @Test
    public void theClickCooldownOfAMenuDoesNotBlockAnotherMenu() throws IOException {
        Menu slow = this.clickMenu("cooldown_slow", 60_000);
        Menu fast = this.clickMenu("cooldown_fast", 0);
        PlayerMock player = this.player();

        this.open(player, slow);
        assertTrue(this.clicked(player, "cooldown_slow"));
        assertFalse(this.clicked(player, "cooldown_slow"), "the second click in the slow menu waits");

        this.open(player, fast);
        assertTrue(this.clicked(player, "cooldown_fast"), "the slow menu's cooldown does not apply here");
        assertTrue(this.clicked(player, "cooldown_fast"));

        this.open(player, slow);
        assertFalse(this.clicked(player, "cooldown_slow"), "the slow menu's cooldown is still running");
    }

    @Test
    public void theMenuCommandListsTheValuesAndWhereTheyComeFrom() throws IOException {
        this.load("settings_command", """
                name: "Settings"
                size: 9
                settings:
                  close-on-move: false
                items: {}
                """);
        while (server.getConsoleSender().nextMessage() != null) {
        }

        server.dispatchCommand(server.getConsoleSender(), "zmenu settings menu runtime_settings_command");
        List<String> lines = new ArrayList<>();
        for (String message = server.getConsoleSender().nextMessage(); message != null; message = server.getConsoleSender().nextMessage()) {
            lines.add(message);
        }

        assertTrue(lines.stream().anyMatch(line -> line.contains("close-on-move") && line.contains("false") && line.contains("[menu]")), lines.toString());
        assertTrue(lines.stream().anyMatch(line -> line.contains("close-on-damage") && line.contains("config.yml")), lines.toString());
    }

    @Test
    public void aMenuTakesTheSettingsOfItsPatternsAndItsOwnWin() throws Exception {
        File patternFile = new File(plugin.getDataFolder(), "patterns/runtime_settings_pattern.yml");
        patternFile.getParentFile().mkdirs();
        Files.writeString(patternFile.toPath(), """
                name: "runtime_settings_pattern"
                size: 9
                settings:
                  close-on-move: false
                  close-on-damage: false
                items: {}
                """);
        Pattern pattern = plugin.getPatternManager().loadPattern(patternFile);
        try {
            assertEquals(Optional.of(false), pattern.settings().get(ZMenuSettings.CLOSE_ON_MOVE));
            Menu menu = this.load("settings_with_pattern", """
                    name: "Pattern"
                    size: 9
                    patterns: [ "runtime_settings_pattern" ]
                    settings:
                      close-on-damage: true
                    items: {}
                    """);
            PlayerMock player = this.player();
            player.setOp(true);
            this.open(player, menu);

            assertFalse(view(player).setting(ZMenuSettings.CLOSE_ON_MOVE), "from the pattern");
            assertTrue(view(player).setting(ZMenuSettings.CLOSE_ON_DAMAGE), "the menu's own value wins");

            messages(player);
            server.dispatchCommand(player, "zmenu settings menu");
            List<String> lines = messages(player);
            assertTrue(lines.stream().anyMatch(line -> line.contains("close-on-move") && line.contains("[pattern runtime_settings_pattern]")), lines.toString());
            assertTrue(lines.stream().anyMatch(line -> line.contains("close-on-damage") && line.contains("[menu]")), lines.toString());
        } finally {
            plugin.getPatternManager().unregisterPattern(pattern);
            patternFile.delete();
        }
    }

    @Test
    public void aPatternWaitsForTheSettingsOfItsAddon() throws Exception {
        File patternFile = new File(plugin.getDataFolder(), "patterns/runtime_waiting_pattern.yml");
        patternFile.getParentFile().mkdirs();
        Files.writeString(patternFile.toPath(), """
                name: "runtime_waiting_pattern"
                size: 9
                settings:
                  patternaddon:
                    max-claims: 2
                items: {}
                """);
        Plugin addon = MockBukkit.createMockPlugin("PatternAddon");
        try {
            assertNull(plugin.getPatternManager().loadPattern(patternFile));
            assertTrue(plugin.getPatternManager().getPattern("runtime_waiting_pattern").isEmpty());

            plugin.getSettingsService().register(addon, ADDON_SCHEMA);

            Pattern pattern = plugin.getPatternManager().getPattern("runtime_waiting_pattern").orElseThrow();
            assertEquals(Optional.of(2), pattern.settings().get(MAX_CLAIMS));
            plugin.getPatternManager().unregisterPattern(pattern);
        } finally {
            server.getPluginManager().disablePlugin(addon);
            patternFile.delete();
        }
    }

    @Test
    public void aMenuWaitsAgainWhenItsAddonIsDisabled() throws Exception {
        File file = this.write("settings_addon_again", """
                name: "Settings"
                size: 9
                settings:
                  againaddon:
                    max-claims: 7
                items: {}
                """);
        var key = ZMenuKeys.fileKey(ZMenuKeys.NAMESPACE, "runtime_settings_addon_again");
        Plugin addon = MockBukkit.createMockPlugin("AgainAddon");
        plugin.getSettingsService().register(addon, ADDON_SCHEMA);
        try {
            this.manager.loadInventory(plugin, file);
            assertTrue(this.manager.getInventory(key).isPresent());

            server.getPluginManager().disablePlugin(addon);
            assertTrue(this.manager.getInventory(key).isEmpty(), "the menu waits for the addon again");

            server.getPluginManager().enablePlugin(addon);
            plugin.getSettingsService().register(addon, ADDON_SCHEMA);
            Menu menu = this.manager.getInventory(key).orElseThrow();
            assertEquals(Optional.of(7), menu.getSettings().get(MAX_CLAIMS));
        } finally {
            server.getPluginManager().disablePlugin(addon);
        }
    }

    @Test
    public void aMenuWaitsAgainWhenTheAddonOfItsPatternIsDisabled() throws Exception {
        File patternFile = new File(plugin.getDataFolder(), "patterns/runtime_again_pattern.yml");
        patternFile.getParentFile().mkdirs();
        Files.writeString(patternFile.toPath(), """
                name: "runtime_again_pattern"
                size: 9
                settings:
                  patternagainaddon:
                    max-claims: 4
                items: {}
                """);
        Plugin addon = MockBukkit.createMockPlugin("PatternAgainAddon");
        plugin.getSettingsService().register(addon, ADDON_SCHEMA);
        try {
            plugin.getPatternManager().loadPattern(patternFile);
            Menu menu = this.load("settings_again_with_pattern", """
                    name: "Pattern"
                    size: 9
                    patterns: [ "runtime_again_pattern" ]
                    items: {}
                    """);
            assertEquals(Optional.of(4), menu.getEffectiveSettings().get(MAX_CLAIMS));

            server.getPluginManager().disablePlugin(addon);
            assertTrue(plugin.getPatternManager().getPattern("runtime_again_pattern").isEmpty());
            assertTrue(this.manager.getInventory(menu.key()).isEmpty(), "the menu waits for its pattern");

            server.getPluginManager().enablePlugin(addon);
            plugin.getSettingsService().register(addon, ADDON_SCHEMA);
            Menu again = this.manager.getInventory(menu.key()).orElseThrow();
            assertEquals(Optional.of(4), again.getEffectiveSettings().get(MAX_CLAIMS));
        } finally {
            server.getPluginManager().disablePlugin(addon);
            plugin.getPatternManager().getPattern("runtime_again_pattern").ifPresent(plugin.getPatternManager()::unregisterPattern);
            patternFile.delete();
        }
    }

    @Test
    public void allClicksTypeOfAPatternIsWhatAllMeansInTheMenu() throws Exception {
        File patternFile = new File(plugin.getDataFolder(), "patterns/runtime_clicks_pattern.yml");
        patternFile.getParentFile().mkdirs();
        Files.writeString(patternFile.toPath(), """
                name: "runtime_clicks_pattern"
                size: 9
                settings:
                  all-clicks-type: [ LEFT ]
                items: {}
                """);
        Pattern pattern = plugin.getPatternManager().loadPattern(patternFile);
        try {
            YamlConfiguration menu = new YamlConfiguration();
            menu.set("patterns", List.of("runtime_clicks_pattern"));
            assertEquals(List.of(ClickType.LEFT), MenuSettingsSupport.allClickTypes(menu, plugin.getPatternManager()));

            menu.set("settings.all-clicks-type", List.of("RIGHT"));
            assertEquals(List.of(ClickType.RIGHT), MenuSettingsSupport.allClickTypes(menu, plugin.getPatternManager()), "the menu's own value wins");
        } finally {
            plugin.getPatternManager().unregisterPattern(pattern);
            patternFile.delete();
        }
    }

    @Test
    public void dialogsAndFormsOnlyTakeTheSettingsThatApplyToThem() {
        YamlConfiguration toast = new YamlConfiguration();
        toast.set("settings.enable-toast", false);
        assertEquals(Optional.of(false), MenuSettingsSupport.readFormSettings(toast).get(ZMenuSettings.TOAST));

        YamlConfiguration move = new YamlConfiguration();
        move.set("settings.close-on-move", false);
        assertThrows(IllegalArgumentException.class, () -> MenuSettingsSupport.readFormSettings(move));
    }

    @Test
    public void theMenuCommandWithoutAMenuNeedsAnOpenOne() {
        PlayerMock player = this.player();
        player.setOp(true);
        messages(player);

        server.dispatchCommand(player, "zmenu settings menu");

        assertTrue(messages(player).stream().anyMatch(line -> line.contains("open one")));
    }

    @Test
    public void allClicksTypeOfAMenuDecidesWhichClicksRunItsButtons() throws IOException {
        Menu menu = this.load("settings_clicks", "name: \"Clicks\"\nsize: 9\n"
                + "settings:\n  all-clicks-type: [ LEFT ]\n"
                + "items:\n  button:\n    slot: 0\n" + item("STONE")
                + "    actions:\n      - type: message\n        messages: [\"clicked clicks\"]\n");
        PlayerMock player = this.player();
        this.open(player, menu);

        this.click(player, 0, ClickType.RIGHT);
        assertFalse(messages(player).stream().anyMatch(message -> message.contains("clicked clicks")), "RIGHT is not in the menu's click types");

        this.click(player, 0, ClickType.LEFT);
        assertTrue(messages(player).stream().anyMatch(message -> message.contains("clicked clicks")));
    }
}
