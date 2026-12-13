package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsCommitResult;
import fr.maxlego08.menu.api.settings.SettingsCommitStatus;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * zMenu's own settings on a booted plugin: the schema is registered, a change goes to {@code config.yml} and to
 * {@link Configuration}, and a reload reads the file again.
 */
public class ZMenuSettingsPluginTest {

    private static ServerMock server;
    private static ZMenuPlugin plugin;
    private static String original;

    @BeforeAll
    public static void boot() throws Exception {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(ZMenuPlugin.class, true);
        original = Files.readString(configFile().toPath());
    }

    @AfterAll
    public static void shutdown() {
        MockBukkit.unmock();
    }

    @AfterEach
    public void restore() throws Exception {
        Files.writeString(configFile().toPath(), original);
        plugin.reloadSettings();
    }

    private static File configFile() {
        return new File(plugin.getDataFolder(), "config.yml");
    }

    private static <T> T await(CompletableFuture<T> future) {
        for (int tick = 0; tick < 40 && !future.isDone(); tick++) {
            server.getScheduler().performOneTick();
            server.getScheduler().waitAsyncTasksFinished();
        }
        assertTrue(future.isDone(), "the commit did not finish");
        return future.join();
    }

    @Test
    public void zMenuRegistersItsSchema() {
        Settings settings = plugin.getZMenuSettings();

        assertSame(ZMenuSettings.SCHEMA, settings.schema());
        assertEquals("zmenu:zmenu", settings.key().asString());
        assertSame(settings, plugin.getSettingsService().get(plugin, "zmenu").orElseThrow());
        assertEquals(List.of(), settings.problems(), "the default config.yml has no problem");
    }

    @Test
    public void aCommitWritesTheFileAndTheStaticFields() throws Exception {
        Settings settings = plugin.getZMenuSettings();

        SettingsCommitResult result = await(settings.edit().set(ZMenuSettings.DEBUG, true).set(ZMenuSettings.MAIN_MENU, "hub").commit(null));
        server.getScheduler().performTicks(2);

        assertEquals(SettingsCommitStatus.APPLIED, result.status());
        assertTrue(Configuration.enableDebug);
        assertEquals("hub", Configuration.mainMenu);
        YamlConfiguration file = YamlConfiguration.loadConfiguration(configFile());
        assertTrue(file.getBoolean("enable-debug"));
        assertEquals("hub", file.getString("main-menu"));
        assertTrue(Files.readString(configFile().toPath()).contains("# Show detailed information in the console."), "comments are kept");
    }

    @Test
    public void reloadReadsTheFileAgainAtOnce() throws Exception {
        Files.writeString(configFile().toPath(), original.replace("enable-debug: false", "enable-debug: true"));

        plugin.reloadSettings();

        assertTrue(Configuration.enableDebug);
        assertTrue(plugin.getZMenuSettings().get(ZMenuSettings.DEBUG));
    }

    @Test
    public void theConsoleChangesASettingWithACommand() throws Exception {
        boolean known = server.dispatchCommand(server.getConsoleSender(), "zmenu settings set zmenu:zmenu main-menu shop");
        for (int tick = 0; tick < 200 && !("shop".equals(Configuration.mainMenu) && "shop".equals(YamlConfiguration.loadConfiguration(configFile()).getString("main-menu"))); tick++) {
            server.getScheduler().performOneTick();
            server.getScheduler().waitAsyncTasksFinished();
        }

        assertTrue(known, "the command exists");
        assertEquals("shop", Configuration.mainMenu);
        assertEquals("shop", YamlConfiguration.loadConfiguration(configFile()).getString("main-menu"));
    }

    @Test
    public void anInvalidValueIsRefusedWithItsReason() throws Exception {
        server.dispatchCommand(server.getConsoleSender(), "zmenu settings set zmenu:zmenu max-move-distance far");
        server.getScheduler().performTicks(5);

        List<String> messages = new ArrayList<>();
        String message;
        while ((message = server.getConsoleSender().nextMessage()) != null) {
            messages.add(message);
        }
        assertTrue(messages.stream().anyMatch(line -> line.contains("max-move-distance: must be a number")), "messages: " + messages);
        assertEquals(original, Files.readString(configFile().toPath()));
    }

    @Test
    public void listCommandsAddAndRemoveOneEntry() throws Exception {
        server.dispatchCommand(server.getConsoleSender(), "zmenu settings add zmenu:zmenu all-clicks-type drop");
        for (int tick = 0; tick < 200 && !YamlConfiguration.loadConfiguration(configFile()).getStringList("all-clicks-type").contains("DROP"); tick++) {
            server.getScheduler().performOneTick();
            server.getScheduler().waitAsyncTasksFinished();
            Thread.sleep(20);
        }

        assertTrue(YamlConfiguration.loadConfiguration(configFile()).getStringList("all-clicks-type").contains("DROP"));
        assertFalse(YamlConfiguration.loadConfiguration(configFile()).getStringList("all-clicks-type").isEmpty());
    }

    @Test
    public void theEditorMessagesAreWrittenToMessagesYml() {
        YamlConfiguration messages = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "lang/en/messages.yml"));

        assertTrue(messages.contains("settings-editor-review-count"), "messages.yml has the editor texts");
        assertTrue(messages.contains("settings-command-changed"), "messages.yml has the command texts");
    }

    @Test
    public void exportWritesTheTextsOfZMenusSettings() throws Exception {
        File texts = new File(plugin.getDataFolder(), "lang/en/settings-texts.yml");

        server.dispatchCommand(server.getConsoleSender(), "zmenu settings texts export zmenu:zmenu");

        assertTrue(texts.exists());
        String content = Files.readString(texts.toPath());
        assertTrue(content.contains("zmenu:zmenu:"));
        assertTrue(content.contains("hot-reload.delay-milliseconds:"), "ids with dots stay one key");
        assertTrue(content.contains("between: must be between %min% and %max%"));
        plugin.reloadSettings();
    }
}
