package fr.maxlego08.menu.api.settings;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SettingTypesTest {

    private enum Mode {
        ATTACHMENT, SET_OP, NONE
    }

    @Test
    public void booleansReadYamlAndCommonWords() {
        assertEquals(SettingResult.ok(true), SettingTypes.BOOLEAN.read(true));
        assertEquals(SettingResult.ok(false), SettingTypes.BOOLEAN.read("off"));
        assertEquals(SettingResult.ok(true), SettingTypes.BOOLEAN.parse(" Yes "));
        assertFalse(SettingTypes.BOOLEAN.read(1).hasValue());
        assertFalse(SettingTypes.BOOLEAN.parse("maybe").hasValue());
    }

    @Test
    public void integersAreReadExactly() {
        assertEquals(SettingResult.ok(600), SettingTypes.INTEGER.read(600));
        assertEquals(SettingResult.ok(600), SettingTypes.INTEGER.read(600L));
        assertEquals(SettingResult.ok(10), SettingTypes.INTEGER.read(10.0));
        assertEquals(SettingResult.ok(42), SettingTypes.INTEGER.parse(" 42 "));
        assertEquals(List.of("must be a whole number"), SettingTypes.INTEGER.read(1.5).problemTexts());
        assertEquals(List.of("is too large"), SettingTypes.INTEGER.read(3_000_000_000L).problemTexts());
        assertEquals(List.of("must be a whole number"), SettingTypes.INTEGER.parse("ten").problemTexts());
        assertFalse(SettingTypes.INTEGER.read(List.of(1)).hasValue());
    }

    @Test
    public void longsKeepEveryDigit() {
        long beyondFloat = (1L << 24) + 1;
        assertEquals(SettingResult.ok(beyondFloat), SettingTypes.LONG.read(beyondFloat));
        assertEquals(SettingResult.ok(Long.MAX_VALUE), SettingTypes.LONG.parse(Long.toString(Long.MAX_VALUE)));
        assertEquals(List.of("is too large"), SettingTypes.LONG.parse("9223372036854775808").problemTexts());
    }

    @Test
    public void decimalsAreFinite() {
        assertEquals(SettingResult.ok(2.0), SettingTypes.DOUBLE.read(2));
        assertEquals(SettingResult.ok(0.25), SettingTypes.DOUBLE.parse("0.25"));
        assertEquals("2", SettingTypes.DOUBLE.format(2.0));
        assertEquals("0.1", SettingTypes.DOUBLE.format(0.1));
        assertEquals(List.of("is too large"), SettingTypes.DOUBLE.parse("1e400").problemTexts());
        assertFalse(SettingTypes.DOUBLE.parse("NaN").hasValue());
    }

    @Test
    public void stringsReadScalarsOnly() {
        assertEquals(SettingResult.ok("example"), SettingTypes.STRING.read("example"));
        assertEquals(SettingResult.ok("12"), SettingTypes.STRING.read(12));
        assertFalse(SettingTypes.STRING.read(List.of("a")).hasValue());
    }

    @Test
    public void enumsMatchNamesLoosely() {
        EnumSettingType<Mode> type = SettingTypes.enumeration(Mode.class);
        assertEquals(SettingResult.ok(Mode.SET_OP), type.read("set-op"));
        assertEquals(SettingResult.ok(Mode.SET_OP), type.parse("Set Op"));
        assertEquals(SettingResult.ok(Mode.NONE), type.read(Mode.NONE));
        assertEquals("SET_OP", type.write(Mode.SET_OP));
        assertEquals(List.of(Mode.ATTACHMENT, Mode.SET_OP, Mode.NONE), type.choices());
        assertEquals(List.of("unknown value 'deop', expected one of: attachment, set_op, none"), type.parse("deop").problemTexts());
    }

    @Test
    public void listsKeepTheReadableEntriesAndReportTheOthers() {
        ListSettingType<Mode> type = SettingTypes.list(SettingTypes.enumeration(Mode.class));
        SettingResult<List<Mode>> result = type.read(List.of("none", "deop", "attachment"));

        assertEquals(List.of(Mode.NONE, Mode.ATTACHMENT), result.value());
        assertEquals(1, result.problems().size());
        assertTrue(result.problemTexts().getFirst().startsWith("entry 2 (deop) unknown value"));
        assertEquals(SettingResult.ok(List.of(Mode.NONE)), type.read("none"));
        assertEquals(List.of("NONE", "SET_OP"), type.write(List.of(Mode.NONE, Mode.SET_OP)));
    }

    @Test
    public void listsAreTypedOneEntryPerLine() {
        ListSettingType<String> type = SettingTypes.list(SettingTypes.STRING);

        assertEquals(SettingResult.ok(List.of("a, b", "c")), type.parse("a, b\n\n  c  \r\n"));
        assertEquals("a, b\nc", type.format(List.of("a, b", "c")));
        assertEquals(SettingResult.ok(List.of()), type.parse(""));

        SettingResult<List<Integer>> invalid = SettingTypes.list(SettingTypes.INTEGER).parse("1\ntwo");
        assertEquals(List.of("line 2 (two) must be a whole number"), invalid.problemTexts());
    }

    @Test
    public void durationsReadBareNumbersInTheirUnit() {
        DurationSettingType millis = SettingTypes.duration(ChronoUnit.MILLIS);

        assertEquals(SettingResult.ok(Duration.ofMillis(500)), millis.read(500));
        assertEquals(SettingResult.ok(Duration.ofSeconds(90)), millis.parse("1m30s"));
        assertEquals(SettingResult.ok(Duration.ofSeconds(10)), millis.parse("10 S"));
        assertEquals(500L, millis.write(Duration.ofMillis(500)));
        assertEquals("1m30s", millis.format(Duration.ofSeconds(90)));
        assertEquals("0ms", millis.format(Duration.ZERO));
        assertFalse(millis.parse("10x").hasValue());
        assertFalse(millis.parse("-5").hasValue());

        DurationSettingType seconds = SettingTypes.duration(ChronoUnit.SECONDS);
        assertEquals(SettingResult.ok(Duration.ofSeconds(30)), seconds.read(30));
        assertEquals("1s500ms", seconds.write(Duration.ofMillis(1500)));
        assertEquals(SettingResult.ok(Duration.ofMillis(1500)), seconds.read("1s500ms"));
    }

    @Test
    public void durationsRefuseUnitsWithoutSuffix() {
        assertThrows(IllegalArgumentException.class, () -> SettingTypes.duration(ChronoUnit.WEEKS));
    }
}
