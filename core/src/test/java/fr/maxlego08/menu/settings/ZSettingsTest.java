package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.settings.ApplyMode;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingChange;
import fr.maxlego08.menu.api.settings.SettingsChangeCause;
import fr.maxlego08.menu.api.settings.SettingsCommitResult;
import fr.maxlego08.menu.api.settings.SettingsCommitStatus;
import fr.maxlego08.menu.api.settings.SettingsLoad;
import fr.maxlego08.menu.api.settings.SettingsSchema;
import fr.maxlego08.menu.api.settings.SettingsTransaction;
import fr.maxlego08.menu.api.settings.SettingsUpdate;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ZSettingsTest {

    private static final Setting<Boolean> DEBUG = Setting.bool("enable-debug").defaultValue(false).build();
    private static final Setting<Integer> SAVE_INTERVAL = Setting.integer("seconds-save-player-data").defaultValue(600).range(60, 3600).apply(ApplyMode.RELOAD).build();
    private static final Setting<String> MAIN_MENU = Setting.text("main-menu").defaultValue("example").build();
    private static final SettingsSchema SCHEMA = SettingsSchema.builder("test").settings(DEBUG, SAVE_INTERVAL, MAIN_MENU).build();

    private static final String FILE = """
            # Shows hidden errors.
            enable-debug: false
            # Seconds between two saves.
            seconds-save-player-data: 600
            storage-type: SQLITE
            """;

    @TempDir
    Path folder;

    private File file;
    private SettingsTestSupport.DirectRuntime runtime;
    private ZSettings settings;

    @BeforeEach
    public void setUp() throws Exception {
        this.file = this.folder.resolve("config.yml").toFile();
        Files.writeString(this.file.toPath(), FILE);
        this.runtime = new SettingsTestSupport.DirectRuntime();
        this.settings = this.create(null);
        this.settings.reload();
    }

    private ZSettings create(YamlConfiguration defaults) {
        return new ZSettings(ZMenuKeys.fileKey("Test", "test"), SettingsTestSupport.plugin("Test"), SCHEMA, new SettingsFileStore(this.file, defaults), this.runtime);
    }

    private String fileText() throws Exception {
        return Files.readString(this.file.toPath(), StandardCharsets.UTF_8);
    }

    private SettingsCommitResult commit(SettingsTransaction transaction) {
        return transaction.commit(SettingsTestSupport.player("Admin")).join();
    }

    @Test
    public void keyIsThePluginAndTheSchema() {
        assertEquals("test:test", this.settings.key().asString());
    }

    @Test
    public void reloadReadsTheFileAndLogsItsProblems() throws Exception {
        Files.writeString(this.file.toPath(), "seconds-save-player-data: 7200\nenable-debug: perhaps\n");

        SettingsLoad load = this.settings.reload();

        assertEquals(7200, this.settings.get(SAVE_INTERVAL));
        assertFalse(this.settings.get(DEBUG));
        assertEquals(2, load.problems().size());
        assertEquals(load.problems(), this.settings.problems());
        assertTrue(this.runtime.log.contains("WARNING [test:test] config.yml, seconds-save-player-data: must be between 60 and 3600"));
    }

    @Test
    public void defaultsOfTheJarFillMissingValues() throws Exception {
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.loadFromString("main-menu: from-jar\n");
        ZSettings withDefaults = this.create(defaults);

        withDefaults.reload();

        assertEquals("from-jar", withDefaults.get(MAIN_MENU));
    }

    @Test
    public void commitWritesOnlyTheChangedSettingsAndKeepsTheRest() throws Exception {
        List<SettingsUpdate> updates = new ArrayList<>();
        List<String> debugChanges = new ArrayList<>();
        this.settings.listen(updates::add);
        this.settings.listen(DEBUG, (oldValue, newValue) -> debugChanges.add(oldValue + "->" + newValue));

        SettingsCommitResult result = this.commit(this.settings.edit().set(DEBUG, true).set(SAVE_INTERVAL, 1200));

        assertEquals(SettingsCommitStatus.APPLIED, result.status());
        assertEquals(List.of(SAVE_INTERVAL), result.pendingEffect().stream().map(SettingChange::setting).toList());
        assertTrue(this.settings.get(DEBUG));
        assertEquals(1200, this.settings.get(SAVE_INTERVAL));
        assertEquals(List.of("false->true"), debugChanges);
        assertEquals(1, updates.size());
        assertEquals(SettingsChangeCause.EDIT, updates.getFirst().cause());
        assertEquals("Admin", updates.getFirst().actor().getName());

        YamlConfiguration written = YamlConfiguration.loadConfiguration(this.file);
        assertTrue(written.getBoolean("enable-debug"));
        assertEquals(1200, written.getInt("seconds-save-player-data"));
        assertEquals("SQLITE", written.getString("storage-type"));
        assertFalse(written.contains("main-menu"), "an unchanged setting is not written");
        assertEquals(List.of("Shows hidden errors."), written.getComments("enable-debug"));
        assertEquals(List.of("Seconds between two saves."), written.getComments("seconds-save-player-data"));
        assertTrue(this.runtime.log.contains("INFO [test:test] Admin changed enable-debug: false -> true"));
        assertEquals(1, this.runtime.events.size());
    }

    @Test
    public void aSettingAddedToTheFileGetsTheCommentsOfTheJar() throws Exception {
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.loadFromString("# Shows hidden errors, from the jar.\nenable-debug: false\n# The menu of /menu.\n# Any menu of the inventories folder.\nmain-menu: example # a name\n");
        ZSettings withDefaults = this.create(defaults);
        withDefaults.reload();

        SettingsCommitResult result = this.commit(withDefaults.edit().set(MAIN_MENU, "shop").set(DEBUG, true));

        assertEquals(SettingsCommitStatus.APPLIED, result.status());
        YamlConfiguration written = YamlConfiguration.loadConfiguration(this.file);
        assertEquals("shop", written.getString("main-menu"));
        assertEquals(List.of("The menu of /menu.", "Any menu of the inventories folder."), written.getComments("main-menu"));
        assertEquals(List.of("a name"), written.getInlineComments("main-menu"));
        assertEquals(List.of("Shows hidden errors."), written.getComments("enable-debug"), "the comments of the file are kept");
    }

    @Test
    public void commitWithoutChangeWritesNothing() throws Exception {
        SettingsCommitResult result = this.commit(this.settings.edit().set(DEBUG, false));

        assertEquals(SettingsCommitStatus.NO_CHANGES, result.status());
        assertEquals(FILE, this.fileText());
        assertTrue(this.runtime.events.isEmpty());
    }

    @Test
    public void invalidValuesAreRefused() throws Exception {
        SettingsCommitResult result = this.commit(this.settings.edit().set(SAVE_INTERVAL, 10));

        assertEquals(SettingsCommitStatus.INVALID, result.status());
        assertEquals("must be between 60 and 3600", result.problems().get(SAVE_INTERVAL).getFirst().format());
        assertEquals(600, this.settings.get(SAVE_INTERVAL));
        assertEquals(FILE, this.fileText());
    }

    @Test
    public void actorsWithoutPermissionAreRefused() throws Exception {
        this.runtime.permission = actor -> false;

        SettingsCommitResult result = this.commit(this.settings.edit().set(DEBUG, true));

        assertEquals(SettingsCommitStatus.DENIED, result.status());
        assertFalse(this.settings.get(DEBUG));
        assertEquals(FILE, this.fileText());
        assertEquals(SettingsCommitStatus.APPLIED, this.settings.edit().set(DEBUG, true).commit(null).join().status(), "plugin code may change anything");
    }

    @Test
    public void cancelledEventAppliesNothing() throws Exception {
        this.runtime.eventHandler = event -> {
            event.cancel("Maintenance");
            return true;
        };

        SettingsCommitResult result = this.commit(this.settings.edit().set(DEBUG, true));

        assertEquals(SettingsCommitStatus.CANCELLED, result.status());
        assertEquals("Maintenance", result.message().format());
        assertFalse(this.settings.get(DEBUG));
        assertEquals(FILE, this.fileText());
    }

    @Test
    public void aTransactionBasedOnOldValuesConflicts() {
        SettingsTransaction first = this.settings.edit().set(DEBUG, true);
        SettingsTransaction second = this.settings.edit().set(MAIN_MENU, "other");

        assertEquals(SettingsCommitStatus.APPLIED, this.commit(first).status());
        SettingsCommitResult result = this.commit(second);

        assertEquals(SettingsCommitStatus.CONFLICT, result.status());
        assertEquals("example", this.settings.get(MAIN_MENU));
    }

    @Test
    public void aFileEditedByHandIsNeverOverwritten() throws Exception {
        String byHand = FILE.replace("storage-type: SQLITE", "storage-type: MYSQL");
        Files.writeString(this.file.toPath(), byHand);

        SettingsCommitResult result = this.commit(this.settings.edit().set(DEBUG, true));

        assertEquals(SettingsCommitStatus.CONFLICT, result.status());
        assertTrue(result.message().format().contains("changed on disk"));
        assertEquals(byHand, this.fileText());
        assertFalse(this.settings.get(DEBUG));

        this.settings.reload();
        assertEquals(SettingsCommitStatus.APPLIED, this.commit(this.settings.edit().set(DEBUG, true)).status());
        assertEquals("MYSQL", YamlConfiguration.loadConfiguration(this.file).getString("storage-type"));
    }

    @Test
    public void anUnreadableFileAtStartGivesDefaultsAndRefusesChanges() throws Exception {
        String broken = "enable-debug: [true\n";
        Files.writeString(this.file.toPath(), broken);

        SettingsLoad load = this.settings.reload();

        assertFalse(this.settings.get(DEBUG));
        assertEquals(1, load.problems().size());
        assertNull(load.problems().getFirst().setting());
        assertEquals(SettingsCommitStatus.CONFLICT, this.commit(this.settings.edit().set(DEBUG, true)).status());
        assertEquals(broken, this.fileText());
    }

    @Test
    public void aFileBrokenOnReloadKeepsTheCurrentValues() throws Exception {
        Files.writeString(this.file.toPath(), "enable-debug: true\n");
        this.settings.reload();
        assertTrue(this.settings.get(DEBUG));

        Files.writeString(this.file.toPath(), "enable-debug: [false\n");
        SettingsLoad load = this.settings.reload();

        assertTrue(this.settings.get(DEBUG));
        assertEquals(1, load.problems().size());
    }

    @Test
    public void aMissingFileIsCreatedOnTheFirstCommit() throws Exception {
        Files.delete(this.file.toPath());
        this.settings.reload();

        assertEquals(SettingsCommitStatus.APPLIED, this.commit(this.settings.edit().set(MAIN_MENU, "hub")).status());
        assertEquals("hub", YamlConfiguration.loadConfiguration(this.file).getString("main-menu"));
    }

    @Test
    public void reloadTellsTheListenersWhatChanged() throws Exception {
        List<SettingsUpdate> updates = new ArrayList<>();
        Runnable stop = this.settings.listen(updates::add);

        Files.writeString(this.file.toPath(), FILE.replace("enable-debug: false", "enable-debug: true"));
        this.settings.reload();
        this.settings.reload();

        assertEquals(1, updates.size());
        assertEquals(SettingsChangeCause.RELOAD, updates.getFirst().cause());
        assertNull(updates.getFirst().actor());
        assertEquals(List.of(new SettingChange<>(DEBUG, false, true)), updates.getFirst().changes());

        stop.run();
        Files.writeString(this.file.toPath(), FILE);
        this.settings.reload();
        assertEquals(1, updates.size());
    }

    @Test
    public void aFailingListenerDoesNotStopTheOthers() {
        List<String> told = new ArrayList<>();
        this.settings.listen(update -> {
            throw new IllegalStateException("boom");
        });
        this.settings.listen(update -> told.add("second"));

        assertEquals(SettingsCommitStatus.APPLIED, this.commit(this.settings.edit().set(DEBUG, true)).status());
        assertEquals(List.of("second"), told);
    }

    @Test
    public void transactionsTakeTextAndCanBeUndone() {
        SettingsTransaction transaction = this.settings.edit();

        assertFalse(transaction.setText(SAVE_INTERVAL, "5").isSuccess());
        assertTrue(transaction.changes().isEmpty());
        assertTrue(transaction.setText(SAVE_INTERVAL, "900").isSuccess());
        transaction.set(DEBUG, true);
        assertEquals(2, transaction.changes().size());

        transaction.revert(SAVE_INTERVAL);
        assertEquals(List.of(new SettingChange<>(DEBUG, false, true)), transaction.changes());
        transaction.reset(DEBUG);
        assertTrue(transaction.changes().isEmpty());
    }

    @Test
    public void committingAFixedValueClearsItsProblem() throws Exception {
        Files.writeString(this.file.toPath(), "seconds-save-player-data: 7200\n");
        this.settings.reload();
        assertEquals(1, this.settings.problems().size());

        this.commit(this.settings.edit().set(SAVE_INTERVAL, 3600));

        assertTrue(this.settings.problems().isEmpty());
    }
}
