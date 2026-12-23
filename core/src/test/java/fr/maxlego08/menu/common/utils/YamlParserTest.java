package fr.maxlego08.menu.common.utils;

import fr.maxlego08.menu.common.utils.yaml.YamlParser;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The values a pattern puts in place of its placeholders.
 */
class YamlParserTest {

    private static YamlConfiguration parse(String yaml, Map<String, Object> placeholders) throws InvalidConfigurationException {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(yaml);
        return YamlParser.parseConfiguration(configuration, placeholders);
    }

    @Test
    @DisplayName("A boolean value stays a boolean where it is the whole value")
    void booleans() throws InvalidConfigurationException {
        YamlConfiguration parsed = parse("""
                item:
                  splash: '%splash%'
                  arrow: '%arrow%'
                  name: 'Splash: %splash%'
                actions:
                  - type: message
                    mini-message: '%splash%'
                lines:
                  - '%splash%'
                """, Map.of("splash", true, "arrow", false));

        assertTrue(parsed.getBoolean("item.splash", false));
        assertFalse(parsed.getBoolean("item.arrow", true));
        assertEquals("true", parsed.getString("item.splash"));
        assertEquals("Splash: true", parsed.getString("item.name"));
        assertEquals(true, parsed.getMapList("actions").getFirst().get("mini-message"));
        assertEquals(List.of("true"), parsed.getList("lines"));
    }
}
