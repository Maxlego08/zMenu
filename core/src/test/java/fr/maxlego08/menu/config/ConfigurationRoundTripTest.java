package fr.maxlego08.menu.config;

import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.configuration.Feature;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingsLoad;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that {@link ZMenuSettings} reads and writes the default {@code config.yml} as {@code Configuration#load} and
 * {@code #save} did (pinned by this test before the settings rewrite), and that {@link Configuration#apply} fills every
 * static field.
 */
public class ConfigurationRoundTripTest {

    private static final Set<String> NOT_SETTINGS = Set.of("HAS_DIALOG_SUPPORT", "HAS_BEDROCK_INVENTORY_SUPPORT");

    private Map<Field, Object> saved;

    private static List<Field> settingFields() {
        return Arrays.stream(Configuration.class.getDeclaredFields())
                .filter(field -> Modifier.isStatic(field.getModifiers()) && Modifier.isPublic(field.getModifiers()))
                .filter(field -> !Modifier.isFinal(field.getModifiers()))
                .filter(field -> !NOT_SETTINGS.contains(field.getName()))
                .toList();
    }

    private static Map<String, Object> values() throws IllegalAccessException {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Field field : settingFields()) {
            Object value = field.get(null);
            values.put(field.getName(), value instanceof List<?> list ? List.copyOf(list) : value);
        }
        return values;
    }

    private static YamlConfiguration defaultFile() throws Exception {
        try (InputStream stream = ConfigurationRoundTripTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(stream, "config.yml is not on the test classpath");
            YamlConfiguration configuration = new YamlConfiguration();
            configuration.loadFromString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            return configuration;
        }
    }

    private static Map<String, Object> leaves(YamlConfiguration configuration) {
        Map<String, Object> leaves = new LinkedHashMap<>();
        for (String path : configuration.getKeys(true)) {
            if (!configuration.isConfigurationSection(path)) {
                leaves.put(path, configuration.get(path));
            }
        }
        return leaves;
    }

    @BeforeEach
    public void remember() throws IllegalAccessException {
        this.saved = new LinkedHashMap<>();
        for (Field field : settingFields()) {
            this.saved.put(field, field.get(null));
        }
    }

    @AfterEach
    public void restore() throws IllegalAccessException {
        for (Map.Entry<Field, Object> entry : this.saved.entrySet()) {
            entry.getKey().set(null, entry.getValue());
        }
        Configuration.apply(ZMenuSettings.SCHEMA.defaults());
    }

    @Test
    public void theDefaultFileHasEverySettingAndNoProblem() throws Exception {
        YamlConfiguration file = defaultFile();
        SettingsLoad load = ZMenuSettings.SCHEMA.read(file);

        assertEquals(List.of(), load.problems());
        for (Setting<?> setting : ZMenuSettings.SCHEMA.settings()) {
            assertTrue(file.contains(setting.path(), true), "config.yml has no " + setting.path());
        }
    }

    @Test
    public void theDefaultFileMatchesTheDeclaredDefaults() throws Exception {
        assertEquals(ZMenuSettings.SCHEMA.defaults().values(), ZMenuSettings.SCHEMA.read(defaultFile()).snapshot().values());
    }

    @Test
    public void theDeclaredDefaultsMatchTheFieldDefaults() throws Exception {
        Map<String, Object> fieldDefaults = values();
        Configuration.apply(ZMenuSettings.SCHEMA.defaults());
        Map<String, Object> applied = values();

        Map<String, String> different = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : fieldDefaults.entrySet()) {
            if (!Objects.equals(entry.getValue(), applied.get(entry.getKey()))) {
                different.put(entry.getKey(), entry.getValue() + " -> " + applied.get(entry.getKey()));
            }
        }
        assertEquals(Map.of(), different);
    }

    @Test
    public void applyFillsEveryFieldFromTheFile() throws Exception {
        YamlConfiguration file = defaultFile();
        file.set("enable-debug", true);
        file.set("hot-reload.delay-milliseconds", 1500);
        file.set("all-clicks-type", List.of("LEFT", "DROP"));
        file.set("op-grant-method", "set_op");
        file.set("features.custom-items", false);

        Configuration.apply(ZMenuSettings.SCHEMA.read(file).snapshot());

        assertTrue(Configuration.enableDebug);
        assertEquals(1500L, Configuration.hotReloadDelayMilliseconds);
        assertEquals(List.of(ClickType.LEFT, ClickType.DROP), Configuration.allClicksType);
        assertEquals("SET_OP", Configuration.opGrantMethod.name());
        assertEquals(false, Configuration.isEnabled(Feature.CUSTOM_ITEMS));
    }

    @Test
    public void writingEverySettingIntoTheDefaultFileChangesNoKeyAndNoComment() throws Exception {
        YamlConfiguration source = defaultFile();
        Map<String, Object> before = leaves(source);

        YamlConfiguration written = defaultFile();
        ZMenuSettings.SCHEMA.writeAll(written, ZMenuSettings.SCHEMA.read(written).snapshot());
        YamlConfiguration reread = new YamlConfiguration();
        reread.loadFromString(written.saveToString());

        assertEquals(before, leaves(reread));
        for (String path : source.getKeys(true)) {
            assertEquals(source.getComments(path), reread.getComments(path), "comments of " + path);
        }
    }

    @Test
    public void missingKeysUseTheDeclaredDefaults() {
        Configuration.apply(ZMenuSettings.SCHEMA.read(new YamlConfiguration()).snapshot());

        assertEquals(600, Configuration.secondsSavePlayerData, "the one-arg getter used to read 0");
        assertEquals("basic_inventory", Configuration.mainMenu, "the one-arg getter used to read null");
        assertEquals(List.of(ClickType.MIDDLE, ClickType.RIGHT, ClickType.LEFT, ClickType.SHIFT_RIGHT, ClickType.SHIFT_LEFT), Configuration.allClicksType);
        assertEquals(List.of("minecraft-inventory-builder.com"), Configuration.allowedDownloadableWebsite);
    }

    @Test
    public void appliedListsAreCopiesTheCodeMayChange() {
        Configuration.apply(ZMenuSettings.SCHEMA.defaults());

        Configuration.allClicksType.add(ClickType.DROP);

        assertEquals(5, ZMenuSettings.SCHEMA.defaults().get(ZMenuSettings.ALL_CLICKS_TYPE).size());
    }
}
