package fr.maxlego08.menu.api.settings;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SettingTest {

    private static YamlConfiguration yaml(String text) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(text);
        return configuration;
    }

    private static Setting<Integer> saveInterval() {
        return Setting.integer("seconds-save-player-data").defaultValue(600).range(60, 3600).step(5).apply(ApplyMode.RELOAD).build();
    }

    @Test
    public void theIdIsThePathAndTheLabelByDefault() {
        Setting<Boolean> setting = Setting.bool("hot-reload.enable").defaultValue(false).build();

        assertEquals("hot-reload.enable", setting.path());
        assertEquals("Enable", setting.label());
        assertEquals(ApplyMode.LIVE, setting.applyMode());
        assertFalse(setting.isSensitive());
        assertNull(setting.category());
        assertEquals("Enable debug", Setting.bool("enable-debug").defaultValue(false).build().label());
    }

    @Test
    public void builderRefusesBadDeclarations() {
        assertThrows(IllegalArgumentException.class, () -> Setting.bool("Enable Debug"));
        assertThrows(IllegalArgumentException.class, () -> Setting.bool("debug").path("a..b"));
        assertThrows(IllegalStateException.class, () -> Setting.bool("debug").build());
        assertThrows(IllegalStateException.class, () -> Setting.integer("delay").defaultValue(5).range(10, 20).build());
        assertThrows(IllegalArgumentException.class, () -> Setting.integer("delay").step(0));

        BooleanSettingBuilder builder = Setting.bool("debug").defaultValue(false);
        builder.build();
        assertThrows(IllegalStateException.class, builder::build);
    }

    @Test
    public void numberBoundsBecomeHintsAndAValidator() {
        Setting<Integer> setting = saveInterval();

        assertEquals(Optional.of(60), setting.attribute(SettingAttribute.MIN));
        assertEquals(Optional.of(3600), setting.attribute(SettingAttribute.MAX));
        assertEquals(Optional.of(5), setting.attribute(SettingAttribute.STEP));
        assertTrue(setting.parse("120").isSuccess());
        assertEquals(List.of("must be between 60 and 3600"), setting.parse("7200").problemTexts());
        assertEquals(List.of("must be at least 0"), Setting.longNumber("cooldown").defaultValue(1L).min(0L).build().parse("-1").problemTexts());
    }

    @Test
    public void readingKeepsOutOfRangeValuesAndReportsThem() throws Exception {
        Setting<Integer> setting = saveInterval();

        SettingResult<Integer> outOfRange = setting.read(yaml("seconds-save-player-data: 7200"));
        assertEquals(7200, outOfRange.value());
        assertEquals(List.of("must be between 60 and 3600"), outOfRange.problemTexts());

        assertEquals(SettingResult.ok(600), setting.read(yaml("")));
        assertEquals(SettingResult.ok(900), setting.read(yaml("seconds-save-player-data: 900")));
    }

    @Test
    public void unreadableValuesFallBackToTheDefaultWithTheReason() throws Exception {
        Setting<Integer> setting = saveInterval();

        SettingResult<Integer> text = setting.read(yaml("seconds-save-player-data: often"));
        assertEquals(600, text.value());
        assertEquals(List.of("must be a whole number"), text.problemTexts());

        SettingResult<Integer> section = setting.read(yaml("seconds-save-player-data:\n  value: 5"));
        assertEquals(600, section.value());
        assertEquals(List.of("is a section, expected a single value"), section.problemTexts());
    }

    @Test
    public void readingUsesTheDefaultsOfTheFile() throws Exception {
        YamlConfiguration file = yaml("");
        file.setDefaults(yaml("seconds-save-player-data: 1200"));

        assertEquals(SettingResult.ok(1200), saveInterval().read(file));
    }

    @Test
    public void writeAndReadGiveTheSameValue() throws Exception {
        Setting<Duration> delay = Setting.duration("hot-reload.delay-milliseconds", ChronoUnit.MILLIS).defaultValue(Duration.ofMillis(500)).build();
        YamlConfiguration file = yaml("hot-reload:\n  enable: true\n");

        delay.write(file, Duration.ofSeconds(2));

        assertEquals(2000L, ((Number) file.get("hot-reload.delay-milliseconds")).longValue());
        assertTrue(file.getBoolean("hot-reload.enable"));
        assertEquals(SettingResult.ok(Duration.ofSeconds(2)), delay.read(yaml(file.saveToString())));
    }

    @Test
    public void durationBoundsUseTheirTextForm() {
        Setting<Duration> delay = Setting.duration("delay", ChronoUnit.MILLIS).defaultValue(Duration.ofMillis(500)).range(Duration.ofMillis(100), Duration.ofSeconds(5)).build();

        assertEquals(List.of("must be between 100ms and 5s"), delay.parse("10s").problemTexts());
    }

    @Test
    public void textOptionsAddValidatorsAndHints() {
        Setting<String> host = Setting.text("host").defaultValue("example.com").notBlank().maxLength(20).matches("[a-z.]+", "a host name").build();

        assertEquals(Optional.of(20), host.attribute(SettingAttribute.MAX_LENGTH));
        assertEquals(List.of("must not be empty", "must be a host name"), host.parse(" ").problemTexts());
        assertEquals(List.of("must have at most 20 characters"), host.parse("abcdefghijklmnopqrstuvwxyz").problemTexts());
    }

    @Test
    public void listOptionsCheckSizeAndEachEntry() {
        Setting<List<String>> hosts = Setting.textList("allowed-downloadable-website")
                .defaultValue(List.of("minecraft-inventory-builder.com"))
                .size(0, 2)
                .each(SettingValidators.matches("[a-z.-]+", "a host name"))
                .sensitive()
                .build();

        assertTrue(hosts.isSensitive());
        assertTrue(hosts.parse("a.com\nb.com").isSuccess());
        assertEquals(List.of("must have at most 2 entries"), hosts.parse("a.com\nb.com\nc.com").problemTexts());
        assertEquals(List.of("entry 1 (A B) must be a host name"), hosts.parse("A B").problemTexts());
    }

    @Test
    public void enumOptionsLabelAndRestrictChoices() {
        Setting<ChronoUnit> unit = Setting.enumeration("unit", ChronoUnit.class)
                .defaultValue(ChronoUnit.SECONDS)
                .allowed(ChronoUnit.SECONDS, ChronoUnit.MINUTES)
                .choiceLabel(value -> "<yellow>" + value.name().toLowerCase())
                .build();

        assertEquals("<yellow>minutes", unit.attribute(SettingAttribute.CHOICE_LABEL).orElseThrow().apply(ChronoUnit.MINUTES));
        assertFalse(unit.parse("hours").isSuccess());
        assertTrue(unit.parse("minutes").isSuccess());
    }

    @Test
    public void visibilityDependsOnOtherValues() {
        Setting<Boolean> enabled = Setting.bool("hot-reload.enable").defaultValue(false).build();
        Setting<Integer> delay = Setting.integer("hot-reload.delay").defaultValue(500).visibleIf(values -> values.get(enabled)).build();
        SettingsSchema schema = SettingsSchema.builder("test").settings(enabled, delay).build();

        assertFalse(delay.isVisible(schema.defaults()));
        assertTrue(delay.isVisible(schema.defaults().with(enabled, true)));
    }
}
