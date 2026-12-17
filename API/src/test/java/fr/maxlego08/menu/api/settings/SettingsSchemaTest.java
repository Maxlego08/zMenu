package fr.maxlego08.menu.api.settings;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SettingsSchemaTest {

    private static final SettingCategory GENERAL = SettingCategory.of("general", "<gold>General");
    private static final SettingCategory DEBUG = SettingCategory.builder("debug").description("<gray>For developers").build();

    private static final Setting<Boolean> ENABLE_DEBUG = Setting.bool("enable-debug").category(DEBUG).defaultValue(false).build();
    private static final Setting<Integer> SAVE_INTERVAL = Setting.integer("seconds-save-player-data").category(GENERAL).defaultValue(600).range(60, 3600).build();
    private static final Setting<String> MAIN_MENU = Setting.text("main-menu").category(GENERAL).defaultValue("example").build();
    private static final Setting<Boolean> HOT_RELOAD = Setting.bool("hot-reload").path("hot-reload.enable").defaultValue(false).build();

    private static final SettingsSchema SCHEMA = SettingsSchema.builder("zmenu")
            .title("<gold>zMenu")
            .categories(GENERAL, DEBUG)
            .settings(ENABLE_DEBUG, SAVE_INTERVAL, MAIN_MENU, HOT_RELOAD)
            .build();

    private static YamlConfiguration yaml(String text) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(text);
        return configuration;
    }

    @Test
    public void schemaKeepsTheDeclarationOrder() {
        assertEquals("zmenu", SCHEMA.id());
        assertEquals("config.yml", SCHEMA.file());
        assertEquals(List.of(GENERAL, DEBUG), SCHEMA.categories());
        assertEquals(List.of(SAVE_INTERVAL, MAIN_MENU), SCHEMA.settings(GENERAL));
        assertEquals(List.of(HOT_RELOAD), SCHEMA.settings(null));
        assertEquals(Optional.of(MAIN_MENU), SCHEMA.setting("main-menu"));
        assertTrue(SCHEMA.contains(HOT_RELOAD));
        assertFalse(SCHEMA.contains(Setting.bool("hot-reload").defaultValue(false).build()));
        assertEquals("Debug", DEBUG.label());
    }

    @Test
    public void schemaRefusesConflictingDeclarations() {
        Setting<Boolean> sameId = Setting.bool("enable-debug").path("other").defaultValue(true).build();
        assertThrows(IllegalArgumentException.class, () -> SettingsSchema.builder("a").settings(ENABLE_DEBUG, sameId).build());

        Setting<Boolean> samePath = Setting.bool("other").path("enable-debug").defaultValue(true).build();
        assertThrows(IllegalArgumentException.class, () -> SettingsSchema.builder("a").settings(ENABLE_DEBUG, samePath).build());

        Setting<Boolean> nested = Setting.bool("nested").path("enable-debug.value").defaultValue(true).build();
        assertThrows(IllegalArgumentException.class, () -> SettingsSchema.builder("a").settings(ENABLE_DEBUG, nested).build());

        assertThrows(IllegalArgumentException.class, () -> SettingsSchema.builder("a").settings(ENABLE_DEBUG).build());
        assertThrows(IllegalArgumentException.class, () -> SettingsSchema.builder("a").categories(GENERAL, SettingCategory.of("general", "x")).build());
        assertThrows(IllegalArgumentException.class, () -> SettingsSchema.builder("Zmenu"));
    }

    @Test
    public void readGivesValuesAndProblemsInSchemaOrder() throws Exception {
        SettingsLoad load = SCHEMA.read(yaml("""
                enable-debug: maybe
                seconds-save-player-data: 7200
                hot-reload:
                  enable: true
                """));

        SettingsSnapshot snapshot = load.snapshot();
        assertFalse(snapshot.get(ENABLE_DEBUG));
        assertEquals(7200, snapshot.get(SAVE_INTERVAL));
        assertEquals("example", snapshot.get(MAIN_MENU));
        assertTrue(snapshot.get(HOT_RELOAD));
        assertEquals(List.of("enable-debug: must be true or false", "seconds-save-player-data: must be between 60 and 3600"),
                load.problems().stream().map(SettingProblem::toString).toList());
    }

    @Test
    public void writeChangesOnlyTheGivenSettings() throws Exception {
        YamlConfiguration file = yaml("""
                # Shows hidden errors.
                enable-debug: false
                # Kept as written.
                main-menu: "custom"
                storage-type: SQLITE
                """);
        SettingsSnapshot snapshot = SCHEMA.read(file).snapshot().with(ENABLE_DEBUG, true).with(MAIN_MENU, "other");

        SCHEMA.write(file, snapshot, List.of(ENABLE_DEBUG));
        YamlConfiguration reread = yaml(file.saveToString());

        assertTrue(reread.getBoolean("enable-debug"));
        assertEquals("custom", reread.getString("main-menu"));
        assertEquals("SQLITE", reread.getString("storage-type"));
        assertEquals(List.of("Shows hidden errors."), reread.getComments("enable-debug"));
        assertEquals(List.of("Kept as written."), reread.getComments("main-menu"));
        assertFalse(reread.contains("seconds-save-player-data"));
    }

    @Test
    public void writeAllThenReadGivesTheSameSnapshotValues() throws Exception {
        SettingsSnapshot snapshot = SCHEMA.defaults().with(SAVE_INTERVAL, 120).with(HOT_RELOAD, true);
        YamlConfiguration file = new YamlConfiguration();

        SCHEMA.writeAll(file, snapshot);
        SettingsLoad load = SCHEMA.read(yaml(file.saveToString()));

        assertEquals(snapshot.values(), load.snapshot().values());
        assertTrue(load.problems().isEmpty());
    }

    @Test
    public void snapshotsAreImmutableAndListTheirChanges() {
        SettingsSnapshot defaults = SCHEMA.defaults();
        SettingsSnapshot changed = defaults.with(ENABLE_DEBUG, true).with(SAVE_INTERVAL, 900);

        assertFalse(defaults.get(ENABLE_DEBUG));
        assertSame(defaults, defaults.with(ENABLE_DEBUG, false));
        assertEquals(List.of(
                new SettingChange<>(ENABLE_DEBUG, false, true),
                new SettingChange<>(SAVE_INTERVAL, 600, 900)
        ), changed.changesSince(defaults));
        assertThrows(UnsupportedOperationException.class, () -> changed.values().clear());
    }

    @Test
    public void foreignSettingsAndSnapshotsAreRefused() {
        Setting<Boolean> foreign = Setting.bool("foreign").defaultValue(false).build();
        SettingsSchema other = SettingsSchema.builder("other").settings(foreign).build();

        assertThrows(IllegalArgumentException.class, () -> SCHEMA.defaults().get(foreign));
        assertThrows(IllegalArgumentException.class, () -> SCHEMA.defaults().changesSince(other.defaults()));
        assertThrows(IllegalArgumentException.class, () -> SCHEMA.write(new YamlConfiguration(), other.defaults(), List.of(foreign)));
        assertThrows(IllegalArgumentException.class, () -> SCHEMA.write(new YamlConfiguration(), SCHEMA.defaults(), List.of(foreign)));
    }
}
