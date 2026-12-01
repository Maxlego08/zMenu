package fr.maxlego08.menu.settings.editor;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.settings.ApplyMode;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingCategory;
import fr.maxlego08.menu.api.settings.SettingsSchema;
import fr.maxlego08.menu.registry.ZRegistryManager;
import fr.maxlego08.menu.settings.SettingsFileStore;
import fr.maxlego08.menu.settings.SettingsTestSupport;
import fr.maxlego08.menu.settings.ZSettings;
import fr.maxlego08.menu.settings.ZSettingsService;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SettingsEditorTest {

    private static final String BASE = "zmenu.settings.test.test";

    private static final SettingCategory GENERAL = SettingCategory.builder("general").label("General").description("Main options").build();
    private static final SettingCategory SECURITY = SettingCategory.of("security", "Security");
    private static final SettingCategory BULK = SettingCategory.of("bulk", "Bulk");

    private static final Setting<Boolean> DEBUG = Setting.bool("debug").category(GENERAL).defaultValue(false).build();
    private static final Setting<Integer> DELAY = Setting.integer("delay").category(GENERAL).defaultValue(50).range(0, 100).step(5)
            .apply(ApplyMode.RELOAD).build();
    private static final Setting<String> MENU = Setting.text("main-menu").category(GENERAL).defaultValue("example").notBlank().build();
    private static final Setting<Integer> DEBUG_LEVEL = Setting.integer("debug-level").category(GENERAL).defaultValue(1).min(0)
            .visibleIf(values -> values.get(SettingsEditorTest.DEBUG)).build();
    private static final Setting<Boolean> OP = Setting.bool("op-commands").category(SECURITY).defaultValue(false).sensitive().build();
    private static final List<Setting<Boolean>> FLAGS = flags();
    private static final SettingsSchema SCHEMA = SettingsSchema.builder("test").title("Test settings").categories(GENERAL, SECURITY, BULK)
            .settings(DEBUG, DELAY, MENU, DEBUG_LEVEL, OP).settings(FLAGS).build();

    @TempDir
    Path folder;

    private File file;
    private ZSettings settings;
    private ZSettingsService service;
    private SettingsEditor editor;
    private final List<SettingsPage> pages = new ArrayList<>();
    private int reloads;
    private Player admin;

    private static List<Setting<Boolean>> flags() {
        List<Setting<Boolean>> flags = new ArrayList<>();
        for (int index = 0; index < 10; index++) {
            flags.add(Setting.bool("flag-" + index).category(BULK).defaultValue(false).build());
        }
        return List.copyOf(flags);
    }

    @BeforeEach
    public void setUp() throws Exception {
        this.file = this.folder.resolve("config.yml").toFile();
        Files.writeString(this.file.toPath(), "debug: false\nmain-menu: example\n");
        this.settings = new ZSettings(ZMenuKeys.fileKey("Test", "test"), SettingsTestSupport.plugin("Test"), SCHEMA,
                new SettingsFileStore(this.file, null), new SettingsTestSupport.DirectRuntime());
        this.settings.reload();
        this.service = new ZSettingsService(SettingsTestSupport.proxy(MenuPlugin.class, "zMenu", Set.of()), new ZRegistryManager());
        this.editor = new SettingsEditor(this.service, (player, page) -> this.pages.add(page), (player, task) -> task.run(), "zmenu.reload",
                player -> this.reloads++);
        this.admin = SettingsTestSupport.player("Admin", BASE, "zmenu.reload");
    }

    private SettingsPage page() {
        return this.pages.getLast();
    }

    private void click(String label, Map<String, Object> values) {
        SettingsPage.Button button = this.page().button(label);
        assertNotNull(button, "no button " + label + " on " + this.page().title() + ", buttons " + this.page().buttons());
        button.action().run(this.admin, SettingInputsTest.values(values));
    }

    private void click(String label) {
        this.click(label, Map.of());
    }

    private String key(Class<? extends SettingInput> type, String label) {
        return this.page().inputs().stream().filter(type::isInstance).filter(input -> input.label().contains(label)).findFirst().orElseThrow().key();
    }

    private Map<String, Object> generalValues(boolean debug, Object delay, String menu) {
        Map<String, Object> values = new HashMap<>();
        values.put(this.key(SettingInput.Bool.class, "Debug"), debug);
        String delayKey = this.page().inputs().stream().filter(input -> input.label().contains("Delay")).findFirst().orElseThrow().key();
        values.put(delayKey, delay);
        values.put(this.key(SettingInput.Text.class, "Main menu"), menu);
        return values;
    }

    @Test
    public void homeListsTheCategoriesThePlayerMaySee() {
        assertTrue(this.editor.open(this.admin, this.settings, null));

        assertEquals("Test settings", this.page().title());
        assertEquals(List.of("General", "Security", "Bulk", "Close"), this.labels());
        assertTrue(this.page().body().getFirst().contains("Test/config.yml"));

        Player helper = SettingsTestSupport.player("Helper", BASE + ".security");
        this.editor.open(helper, this.settings, null);
        assertEquals(List.of("Security", "Close"), this.labels());

        assertFalse(this.editor.open(SettingsTestSupport.player("Nobody"), this.settings, null));
    }

    private List<String> labels() {
        List<String> labels = new ArrayList<>(this.page().buttons().stream().map(SettingsPage.Button::label).toList());
        if (this.page().exit() != null) labels.add(this.page().exit().label());
        return labels;
    }

    @Test
    public void aCategoryPageHasAnInputPerEditableSetting() {
        this.editor.open(this.admin, this.settings, GENERAL);

        assertEquals("Test settings <dark_gray>›</dark_gray> General", this.page().title());
        List<SettingInput> inputs = this.page().inputs();
        assertEquals(3, inputs.size(), "debug-level stays hidden while debug is off");
        assertEquals(new SettingInput.Bool("s0", "<white>Debug</white>", inputs.get(0).tooltip(), false), inputs.get(0));
        assertEquals(new SettingInput.Slider("s1", "<white>Delay</white> <gold>[reload]</gold>", inputs.get(1).tooltip(), 0, 100, 5, 50), inputs.get(1));
        assertEquals(new SettingInput.Text("s2", "<white>Main menu</white>", inputs.get(2).tooltip(), "example", SettingInputs.TEXT_LENGTH, false), inputs.get(2));
        assertTrue(inputs.get(1).tooltip().contains("Takes effect after /zm reload."));
        assertTrue(inputs.get(1).tooltip().contains("delay, default 50"));
        assertEquals(List.of("Main options", "<dark_gray>Hover the name of a setting for what it does."), this.page().body(),
                "the details are in the hover of each input, not above them");
    }

    @Test
    public void sensitiveSettingsAreLocked() {
        this.editor.open(this.admin, this.settings, SECURITY);

        assertTrue(this.page().inputs().isEmpty());
        assertTrue(this.page().body().stream().anyMatch(line -> line.contains("[locked]")));
        assertTrue(this.page().body().stream().anyMatch(line -> line.contains("Sensitive")));
    }

    @Test
    public void invalidValuesComeBackWithTheirProblemAndWhatWasTyped() {
        this.editor.open(this.admin, this.settings, GENERAL);

        this.click("Back", this.generalValues(true, 30f, " "));

        assertTrue(this.page().title().endsWith("General"), "the page is shown again");
        SettingInput menu = this.page().inputs().get(2);
        assertEquals("<white>Main menu</white> <red>✘ must not be empty</red>", menu.label(), "the problem is next to the input");
        assertEquals(" ", ((SettingInput.Text) menu).initial());
        assertTrue(menu.tooltip().contains("<red>✘ must not be empty"));
        assertTrue(this.page().inputs().stream().anyMatch(input -> input.label().contains("Debug level")), "debug is on in the draft, so its child shows");
    }

    @Test
    public void editReviewApplyWritesTheFileAndOffersAReload() throws Exception {
        this.editor.open(this.admin, this.settings, GENERAL);
        this.click("Back", this.generalValues(true, 30f, "hub"));

        assertTrue(this.labels().contains("General <aqua>(3)"));
        this.click("<green>Review changes (3)");
        assertEquals(3, this.page().body().size());
        assertTrue(this.page().body().stream().anyMatch(line -> line.contains("<red>example</red> → <green>hub</green>")));

        this.click("<green>Apply");

        assertTrue(this.page().body().getFirst().contains("3 settings saved"));
        assertTrue(this.page().body().stream().anyMatch(line -> line.contains("Delay: takes effect after a reload.")));
        YamlConfiguration written = YamlConfiguration.loadConfiguration(this.file);
        assertEquals("hub", written.getString("main-menu"));
        assertEquals(30, written.getInt("delay"));
        assertTrue(this.settings.get(DEBUG));

        this.click("<gold>Reload now");
        assertEquals(1, this.reloads);
    }

    @Test
    public void pendingChangesSurviveLeavingAndReopening() {
        this.editor.open(this.admin, this.settings, GENERAL);
        this.click("Back", this.generalValues(true, 50f, "example"));

        this.editor.open(this.admin, this.settings, null);
        assertTrue(this.labels().contains("<green>Review changes (1)"));

        this.editor.forget(this.admin.getUniqueId());
        this.editor.open(this.admin, this.settings, null);
        assertFalse(this.labels().stream().anyMatch(label -> label.contains("Review")));
    }

    @Test
    public void longCategoriesArePaged() {
        this.editor.open(this.admin, this.settings, BULK);

        assertEquals(SettingsEditor.PAGE_SIZE, this.page().inputs().size());
        assertTrue(this.page().title().endsWith("1/2"));
        assertNull(this.page().button("◀ Previous"));

        Map<String, Object> firstPage = new HashMap<>();
        for (int index = 0; index < SettingsEditor.PAGE_SIZE; index++) {
            firstPage.put("s" + index, index == 0);
        }
        this.click("Next ▶", firstPage);

        assertTrue(this.page().title().endsWith("2/2"));
        assertEquals(2, this.page().inputs().size());
        assertNotNull(this.page().button("◀ Previous"));
        this.click("Back", Map.of("s0", false, "s1", false));
        assertTrue(this.labels().contains("Bulk <aqua>(1)"), "the first page's change is kept");
    }

    @Test
    public void resetPutsThePageBackToTheDefaults() {
        this.editor.open(this.admin, this.settings, GENERAL);
        this.click("Back", this.generalValues(true, 80f, "hub"));
        this.click("General <aqua>(3)");

        this.click("<yellow>Reset to defaults");

        assertEquals(false, ((SettingInput.Bool) this.page().inputs().getFirst()).initial());
        this.click("Back", this.generalValues(false, 50f, "example"));
        assertFalse(this.labels().stream().anyMatch(label -> label.contains("Review")));
    }

    @Test
    public void aConflictKeepsTheChangesForAnotherReview() throws Exception {
        this.editor.open(this.admin, this.settings, GENERAL);
        this.click("Back", this.generalValues(false, 50f, "hub"));
        this.click("<green>Review changes (1)");
        Files.writeString(this.file.toPath(), "debug: true\nmain-menu: example\n");

        this.click("<green>Apply");

        assertTrue(this.page().body().getFirst().contains("changed on disk"));
        this.click("<yellow>Read the file and review");
        assertTrue(this.settings.get(DEBUG), "the file was read again");
        assertTrue(this.page().body().stream().anyMatch(line -> line.contains("→ <green>hub</green>")));
        this.click("<green>Apply");
        assertEquals("hub", YamlConfiguration.loadConfiguration(this.file).getString("main-menu"));
        assertTrue(YamlConfiguration.loadConfiguration(this.file).getBoolean("debug"), "the hand edit is kept");
    }

    @Test
    public void outOfRangeValuesAreTextWithTheFileProblem() throws Exception {
        Files.writeString(this.file.toPath(), "delay: 500\n");
        this.settings.reload();

        this.editor.open(this.admin, this.settings, GENERAL);

        SettingInput delay = this.page().inputs().get(1);
        assertInstanceOf(SettingInput.Text.class, delay);
        assertEquals("500", ((SettingInput.Text) delay).initial());
        assertEquals("<white>Delay</white> <gold>[reload]</gold> <gold>⚠ in the file: must be between 0 and 100</gold>", delay.label());
    }

    @Test
    public void userTextIsEscaped() {
        this.editor.open(this.admin, this.settings, GENERAL);
        this.click("Back", this.generalValues(false, 50f, "<red>hub"));
        this.click("<green>Review changes (1)");

        assertTrue(this.page().body().stream().anyMatch(line -> line.contains("\\<red>hub")));
    }

    @Test
    public void discardForgetsEveryChange() {
        this.editor.open(this.admin, this.settings, GENERAL);
        this.click("Back", this.generalValues(true, 50f, "example"));
        this.click("<green>Review changes (1)");

        this.click("<red>Discard all");

        assertFalse(this.labels().stream().anyMatch(label -> label.contains("Review")));
        assertFalse(this.settings.get(DEBUG));
    }
}
