package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsSchema;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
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
}
