package fr.maxlego08.menu.settings.editor;

import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingResult;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SettingInputsTest {

    private enum Mode {
        ATTACHMENT, SET_OP
    }

    static InputValues values(Map<String, Object> values) {
        return new InputValues() {
            @Override
            public String text(String key) {
                return values.get(key) instanceof String text ? text : null;
            }

            @Override
            public Boolean bool(String key) {
                return values.get(key) instanceof Boolean bool ? bool : null;
            }

            @Override
            public Float number(String key) {
                return values.get(key) instanceof Float number ? number : null;
            }
        };
    }

    @Test
    public void booleansAreToggles() {
        Setting<Boolean> setting = Setting.bool("debug").defaultValue(false).build();

        SettingInput input = SettingInputs.input("s0", setting, true, null);

        assertEquals(new SettingInput.Bool("s0", "Debug", null, true), input);
        assertEquals(SettingResult.ok(false), SettingInputs.read(setting, input, values(Map.of("s0", false))));
        assertFalse(SettingInputs.read(setting, input, values(Map.of())).hasValue());
    }

    @Test
    public void enumsAreChoicesWithReadableLabels() {
        Setting<Mode> setting = Setting.enumeration("mode", Mode.class).defaultValue(Mode.ATTACHMENT).build();

        SettingInput.Choice input = assertInstanceOf(SettingInput.Choice.class, SettingInputs.input("s0", setting, Mode.SET_OP, null));

        assertEquals(List.of(new SettingInput.Option("ATTACHMENT", "Attachment", false), new SettingInput.Option("SET_OP", "Set op", true)), input.choices());
        assertEquals(SettingResult.ok(Mode.ATTACHMENT), SettingInputs.read(setting, input, values(Map.of("s0", "ATTACHMENT"))));
    }

    @Test
    public void boundedNumbersAreSlidersAndReadExactly() {
        Setting<Integer> setting = Setting.integer("delay").defaultValue(50).range(0, 100).step(5).build();

        SettingInput input = SettingInputs.input("s0", setting, 50, null);

        assertEquals(new SettingInput.Slider("s0", "Delay", null, 0, 100, 5, 50), input);
        assertEquals(SettingResult.ok(35), SettingInputs.read(setting, input, values(Map.of("s0", 35.0001f))));

        Setting<Double> distance = Setting.decimal("distance").defaultValue(2.0).range(0.0, 10.0).step(0.5).build();
        assertEquals(SettingResult.ok(2.5), SettingInputs.read(distance, SettingInputs.input("s1", distance, 2.0, null), values(Map.of("s1", 2.5f))));
    }

    @Test
    public void outOfRangeOrUnboundedNumbersAreText() {
        Setting<Integer> bounded = Setting.integer("delay").defaultValue(50).range(0, 100).step(5).build();
        Setting<Long> unbounded = Setting.longNumber("cooldown").defaultValue(250L).min(0L).build();
        Setting<Integer> fine = Setting.integer("size").defaultValue(10).range(0, 100000).step(1).build();

        assertEquals(new SettingInput.Text("s0", "Delay", null, "500", SettingInputs.TEXT_LENGTH, false), SettingInputs.input("s0", bounded, 500, null));
        assertInstanceOf(SettingInput.Text.class, SettingInputs.input("s0", unbounded, 250L, null));
        assertInstanceOf(SettingInput.Text.class, SettingInputs.input("s0", fine, 10, null));
        assertEquals(SettingResult.ok(9_000_000_000L), SettingInputs.read(unbounded, SettingInputs.input("s0", unbounded, 250L, null), values(Map.of("s0", "9000000000"))));
    }

    @Test
    public void listsAreMultilineTextWithAHint() {
        Setting<List<ClickType>> setting = Setting.enumList("clicks", ClickType.class).defaultValue(List.of(ClickType.LEFT)).build();

        SettingInput.Text input = assertInstanceOf(SettingInput.Text.class, SettingInputs.input("s0", setting, List.of(ClickType.LEFT, ClickType.RIGHT), null));

        assertTrue(input.multiline());
        assertEquals("LEFT\nRIGHT", input.initial());
        assertTrue(SettingInputs.hint(setting).startsWith("One per line, among: left, shift_left"));
        assertEquals(SettingResult.ok(List.of(ClickType.DROP)), SettingInputs.read(setting, input, values(Map.of("s0", "drop\n"))));
    }

    @Test
    public void typedTextIsShownAgainInsteadOfTheValue() {
        Setting<Integer> setting = Setting.integer("delay").defaultValue(50).range(0, 100).step(5).build();

        SettingInput input = SettingInputs.input("s0", setting, 50, "fifty");

        assertEquals(new SettingInput.Text("s0", "Delay", null, "fifty", SettingInputs.TEXT_LENGTH, false), input);
        SettingResult<Integer> result = SettingInputs.read(setting, input, values(Map.of("s0", "fifty")));
        assertEquals(List.of("must be a whole number"), result.problems());
        assertEquals("fifty", SettingInputs.typed(input, values(Map.of("s0", "fifty"))));
    }

    @Test
    public void durationsAreTextInTheirFormat() {
        Setting<Duration> setting = Setting.duration("delay", ChronoUnit.MILLIS).defaultValue(Duration.ofMillis(500)).build();

        SettingInput input = SettingInputs.input("s0", setting, Duration.ofSeconds(90), null);

        assertEquals("1m30s", ((SettingInput.Text) input).initial());
        assertEquals(SettingResult.ok(Duration.ofSeconds(2)), SettingInputs.read(setting, input, values(Map.of("s0", "2s"))));
    }
}
