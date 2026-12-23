package fr.maxlego08.menu.config;

import dev.dejvokep.boostedyaml.YamlDocument;
import dev.dejvokep.boostedyaml.route.Route;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.zcore.utils.VersionedYamlFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Updates a {@code config.yml} of zMenu 1.2.0.0 (version 1) with the shipped one.
 */
public class ConfigUpdateTest {

    @TempDir
    Path folder;

    @Test
    public void aVersion1FileGetsTheNewOptionsAndKeepsItsFreeKeys() throws IOException {
        File file = this.folder.resolve("config.yml").toFile();
        String previous = """
                config-version: 1
                enable-debug: true
                anti-dupe-actions:
                  - type: console_command
                    commands: ["say hi"]
                database-configuration:
                  properties:
                    useSSL: "false"
                dialog-canvas:
                  resource-pack:
                    target: nexo
                    texture-paths:
                      "minecraft:item/light": "zmenu:canvas/light"
                """;
        Files.writeString(file.toPath(), previous);

        YamlDocument document = VersionedYamlFile.open(file, () -> ConfigUpdateTest.class.getResourceAsStream("/config.yml"), Logger.getLogger("test"),
                VersionedYamlFile.CONFIG_FREE_ROUTES, false, Map.of());

        assertEquals(2, document.getInt(VersionedYamlFile.VERSION_ROUTE));
        assertEquals(previous, Files.readString(this.folder.resolve("config.yml.bak-v1")));
        assertEquals(ZMenuSettings.DIALOG_CANVAS_WIDTH_MARKER_ALPHA.defaultValue(), document.getInt(ZMenuSettings.DIALOG_CANVAS_WIDTH_MARKER_ALPHA.path()));
        assertTrue(document.getBoolean("enable-debug"));
        assertEquals("nexo", document.getString("dialog-canvas.resource-pack.target"));
        assertEquals("zmenu:canvas/light", document.getString(Route.from("dialog-canvas", "resource-pack", "texture-paths", "minecraft:item/light")));
        assertEquals("false", document.getString("database-configuration.properties.useSSL"));
        List<?> actions = document.getList("anti-dupe-actions");
        assertEquals("console_command", ((Map<?, ?>) actions.getFirst()).get("type"));
    }
}
