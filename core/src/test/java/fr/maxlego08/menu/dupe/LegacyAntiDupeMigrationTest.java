package fr.maxlego08.menu.dupe;

import dev.dejvokep.boostedyaml.YamlDocument;
import fr.maxlego08.menu.zcore.utils.VersionedYamlFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyAntiDupeMigrationTest {

    private static final String DEFAULTS = """
            config-version: 1
            enable-anti-dupe: true
            anti-dupe-actions: []
            """;

    private static final String WEBHOOK = "https://discord.com/api/webhooks/1/abc";

    @TempDir
    Path folder;

    private YamlDocument update(String legacy) throws IOException {
        File file = this.folder.resolve("config.yml").toFile();
        Files.writeString(file.toPath(), legacy);
        return VersionedYamlFile.open(file, () -> new ByteArrayInputStream(DEFAULTS.getBytes(StandardCharsets.UTF_8)), Logger.getLogger("test"),
                Set.of("anti-dupe-actions"), false, Map.of("1", DupeAlertService::migrateLegacyKeys));
    }

    @Test
    void legacyDiscordAlertBecomesAnAntiDupeAction() throws IOException {
        YamlDocument document = this.update("""
                enable-anti-dupe: true
                enable-anti-dupe-discord-notification: true
                anti-dupe-discord-webhook-url: "%s"
                anti-dupe-message: "**%%player%%** duped %%itemname%%"
                """.formatted(WEBHOOK));

        List<?> actions = document.getList("anti-dupe-actions");
        assertEquals(1, actions.size());
        Map<?, ?> action = (Map<?, ?>) actions.getFirst();
        assertEquals("discord", action.get("type"));
        assertEquals(WEBHOOK, action.get("webhook"));
        assertEquals("**%player%** duped %item_name%", action.get("message"));
        assertFalse(document.contains("anti-dupe-discord-webhook-url"));
        assertTrue(Files.readString(this.folder.resolve("config.yml.bak-v0")).contains(WEBHOOK));
    }

    @Test
    void disabledOrPlaceholderWebhookWritesNothing() throws IOException {
        YamlDocument document = this.update("""
                enable-anti-dupe-discord-notification: true
                anti-dupe-discord-webhook-url: "https://discord.com/api/webhooks/<your webhook>"
                """);
        assertTrue(document.getList("anti-dupe-actions").isEmpty());
        assertNull(DupeAlertService.legacyDiscordAction(false, WEBHOOK, null));
    }

    @Test
    void existingAntiDupeActionsAreKept() throws IOException {
        YamlDocument document = this.update("""
                enable-anti-dupe-discord-notification: true
                anti-dupe-discord-webhook-url: "%s"
                anti-dupe-actions:
                  - type: console_command
                    commands: ["say hi"]
                """.formatted(WEBHOOK));
        List<?> actions = document.getList("anti-dupe-actions");
        assertEquals(1, actions.size());
        assertEquals("console_command", ((Map<?, ?>) actions.getFirst()).get("type"));
    }
}
