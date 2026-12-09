package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingCategory;
import fr.maxlego08.menu.api.settings.SettingMessages;
import fr.maxlego08.menu.api.settings.SettingsSchema;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ZSettingsTextsTest {

    private enum Mode {
        ATTACHMENT, SET_OP
    }

    private static final SettingCategory GENERAL = SettingCategory.builder("general").label("General").description("Main options").build();
    private static final Setting<Boolean> DEBUG = Setting.bool("enable-debug").category(GENERAL).defaultValue(false).label("Debug")
            .description("Shows hidden errors.").build();
    private static final Setting<Integer> DELAY = Setting.integer("hot-reload.delay").category(GENERAL).defaultValue(5).range(0, 10).build();
    private static final Setting<Mode> MODE = Setting.enumeration("mode", Mode.class).defaultValue(Mode.ATTACHMENT).build();
    private static final SettingsSchema SCHEMA = SettingsSchema.builder("test").title("Test").categories(GENERAL).settings(DEBUG, DELAY, MODE).build();

    @TempDir
    Path folder;

    private File file;
    private ZSettingsTexts texts;
    private ZSettings settings;
    private final List<String> warnings = new ArrayList<>();

    @BeforeEach
    public void setUp() throws Exception {
        this.file = this.folder.resolve("settings-texts.yml").toFile();
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                ZSettingsTextsTest.this.warnings.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        this.texts = new ZSettingsTexts(this.file, logger, () -> "Autres");
        this.settings = new ZSettings(ZMenuKeys.fileKey("Test", "test"), SettingsTestSupport.plugin("Test"), SCHEMA,
                new SettingsFileStore(this.folder.resolve("config.yml").toFile(), null), new SettingsTestSupport.DirectRuntime());
        this.settings.reload();
    }

    private void write(String yaml) throws Exception {
        Files.writeString(this.file.toPath(), yaml);
        this.texts.load();
    }

    @Test
    public void withoutFileTheTextsOfTheCodeAreUsed() {
        this.texts.load();

        assertEquals("Test", this.texts.title(this.settings));
        assertEquals("General", this.texts.label(this.settings, GENERAL));
        assertEquals("Autres", this.texts.label(this.settings, (SettingCategory) null));
        assertEquals("Debug", this.texts.label(this.settings, DEBUG));
        assertEquals("Shows hidden errors.", this.texts.description(this.settings, DEBUG));
        assertEquals("Set op", this.texts.choice(this.settings, MODE, Mode.SET_OP));
        assertEquals("must be a whole number", this.texts.format(SettingMessages.message(SettingMessages.WHOLE_NUMBER)));
    }

    @Test
    public void theFileOverridesEachText() throws Exception {
        this.write("""
                test:test:
                  title: "Réglages"
                  categories:
                    general: { label: "Général", description: "Options principales" }
                  settings:
                    enable-debug: { label: "Débogage", description: "Affiche les erreurs cachées." }
                    hot-reload.delay: { label: "Délai" }
                    mode:
                      choices: { SET_OP: "OP temporaire" }
                problems:
                  between: "doit être entre %min% et %max%"
                """);

        assertEquals("Réglages", this.texts.title(this.settings));
        assertEquals("Général", this.texts.label(this.settings, GENERAL));
        assertEquals("Options principales", this.texts.description(this.settings, GENERAL));
        assertEquals("Débogage", this.texts.label(this.settings, DEBUG));
        assertEquals("Affiche les erreurs cachées.", this.texts.description(this.settings, DEBUG));
        assertEquals("Délai", this.texts.label(this.settings, DELAY), "an id with dots stays one key");
        assertEquals("OP temporaire", this.texts.choice(this.settings, MODE, Mode.SET_OP));
        assertEquals("Attachment", this.texts.choice(this.settings, MODE, Mode.ATTACHMENT));
        assertEquals("doit être entre 0 et 10", this.texts.format(DELAY.parse("50").problems().getFirst()));
        assertTrue(this.texts.check(this.settings).isEmpty());
    }

    @Test
    public void typosAreReported() throws Exception {
        this.write("""
                test:test:
                  titel: "x"
                  categories:
                    generall: { label: "x" }
                  settings:
                    enable-debugg: { label: "x" }
                    enable-debug: { lable: "x" }
                    mode:
                      choices: { DEOP: "x" }
                other:plugin:
                  title: "x"
                """);

        List<String> unknown = this.texts.checkAll(List.of(this.settings));

        assertEquals(List.of(
                "other:plugin/title: no registered settings other:plugin",
                "test:test/categories/generall/label: no category generall",
                "test:test/settings/enable-debug/lable: expected label, description or choices",
                "test:test/settings/enable-debugg/label: no setting enable-debugg",
                "test:test/settings/mode/choices/DEOP: no choice DEOP",
                "test:test/titel: expected title, categories or settings"
        ), unknown);
        assertTrue(this.warnings.stream().anyMatch(line -> line.contains("no setting enable-debugg")));
    }

    @Test
    public void exportWritesEveryTextAndKeepsTheOverrides() throws Exception {
        this.write("""
                # Translations of the settings.
                test:test:
                  settings:
                    enable-debug: { label: "Débogage" }
                """);

        int written = this.texts.export(List.of(this.settings));

        YamlConfiguration exported = YamlConfiguration.loadConfiguration(this.file);
        assertTrue(written > SettingMessages.defaults().size());
        assertEquals("Test", exported.getString("test:test.title"));
        assertEquals("Débogage", this.texts.label(this.settings, DEBUG), "the override is kept");
        assertTrue(Files.readString(this.file.toPath()).contains("hot-reload.delay:"), "an id with dots is written as one key");
        assertEquals("Delay", this.texts.label(this.settings, DELAY));
        assertEquals("must be between %min% and %max%", exported.getString("problems.between"));
        assertTrue(Files.readString(this.file.toPath()).contains("# Translations of the settings."), "comments are kept");
        assertTrue(this.texts.check(this.settings).isEmpty(), "an exported file has no unknown key");
    }

    @Test
    public void aBrokenFileKeepsThePreviousTexts() throws Exception {
        this.write("test:test:\n  title: \"Réglages\"\n");

        Files.writeString(this.file.toPath(), "test:test: [\n");
        this.texts.load();

        assertEquals("Réglages", this.texts.title(this.settings));
        assertTrue(this.warnings.stream().anyMatch(line -> line.contains("cannot be read")));
    }

    @Test
    public void aDeletedFileGivesBackTheCodeTexts() throws Exception {
        this.write("test:test:\n  title: \"Réglages\"\n");

        Files.delete(this.file.toPath());
        this.texts.load();

        assertEquals("Test", this.texts.title(this.settings));
        assertNull(this.texts.description(this.settings, MODE));
    }

    @Test
    public void durationsKeepTheirUnitInMessages() {
        Setting<Duration> delay = Setting.duration("delay", ChronoUnit.MILLIS).defaultValue(Duration.ofMillis(5))
                .range(Duration.ZERO, Duration.ofSeconds(1)).build();

        assertEquals("must be between 0ms and 1s", this.texts.format(delay.parse("5s").problems().getFirst()));
    }

    @Test
    public void renderedMessagesShowTheirValuesAsWritten() throws Exception {
        this.write("""
                problems:
                  unknown-choice: "<red>inconnu : %value%"
                """);

        Component rendered = this.texts.render(SettingMessages.message(SettingMessages.UNKNOWN_CHOICE, "value", "<bold>&ex", "choices", "a"), null);

        assertEquals("inconnu : <bold>&ex", PlainTextComponentSerializer.plainText().serialize(rendered));
    }

    @Test
    public void nestedMessagesAreRenderedToo() {
        this.texts.load();

        Component rendered = this.texts.render(SettingMessages.message(SettingMessages.ENTRY, "index", 2, "value", "<i>x",
                "problem", SettingMessages.message(SettingMessages.WHOLE_NUMBER)), null);

        assertEquals("entry 2 (<i>x) must be a whole number", PlainTextComponentSerializer.plainText().serialize(rendered));
    }
}
