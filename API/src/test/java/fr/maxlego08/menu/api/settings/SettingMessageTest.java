package fr.maxlego08.menu.api.settings;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SettingMessageTest {

    private static final Map<String, String> FRENCH = Map.of(
            "between", "doit être entre %min% et %max%",
            "entry", "entrée %index% (%value%) : %problem%",
            "whole-number", "doit être un nombre entier"
    );

    @Test
    public void builtInMessagesFormatInEnglishWithTheirArguments() {
        SettingMessage message = SettingMessages.message(SettingMessages.BETWEEN, "min", 60, "max", 3600);

        assertEquals("between", message.key());
        assertEquals("must be between 60 and 3600", message.format());
        assertEquals("must be between 60 and 3600", message.toString());
    }

    @Test
    public void translationsReplaceTheTextOfAKey() {
        SettingMessage message = SettingMessages.message(SettingMessages.BETWEEN, "min", 60, "max", 3600);

        assertEquals("doit être entre 60 et 3600", message.format(FRENCH::get));
        assertEquals("must be a number", SettingMessages.message(SettingMessages.NUMBER).format(FRENCH::get), "a key without translation stays English");
    }

    @Test
    public void nestedMessagesAreTranslatedToo() {
        SettingMessage entry = SettingMessages.message(SettingMessages.ENTRY, "index", 2, "value", "ten",
                "problem", SettingMessages.message(SettingMessages.WHOLE_NUMBER));

        assertEquals("entry 2 (ten) must be a whole number", entry.format());
        assertEquals("entrée 2 (ten) : doit être un nombre entier", entry.format(FRENCH::get));
    }

    @Test
    public void messagesWithoutKeyAreShownAsWritten() {
        SettingMessage message = SettingMessage.of("Server in maintenance");

        assertNull(message.key());
        assertEquals("Server in maintenance", message.format(key -> "translated"));
    }

    @Test
    public void mapArgumentsReachesNestedValuesButNotTheTexts() {
        SettingMessage entry = SettingMessages.message(SettingMessages.ENTRY, "index", 1, "value", "<red>x",
                "problem", SettingMessages.message(SettingMessages.UNKNOWN_CHOICE, "value", "<b>", "choices", "a, b"));

        SettingMessage escaped = entry.mapArguments(value -> value.replace("<", "\\<"));

        assertEquals("entry 1 (\\<red>x) unknown value '\\<b>', expected one of: a, b", escaped.format());
    }

    @Test
    public void everyBuiltInKeyHasItsEnglishText() {
        assertTrue(SettingMessages.defaults().size() >= 30);
        assertEquals("must be a whole number", SettingMessages.defaults().get("whole-number"));
        assertThrows(IllegalArgumentException.class, () -> SettingMessages.message("not-a-key"));
        assertThrows(IllegalArgumentException.class, () -> SettingMessage.of("key", "text", "odd"));
    }

    @Test
    public void validatorsAndTypesReturnKeyedMessages() {
        Setting<Integer> setting = Setting.integer("delay").defaultValue(5).range(0, 10).build();

        assertEquals(SettingMessages.BETWEEN, setting.parse("50").problems().getFirst().key());
        assertEquals(SettingMessages.WHOLE_NUMBER, setting.parse("five").problems().getFirst().key());
        assertEquals("doit être un nombre entier", setting.parse("five").problems().getFirst().format(FRENCH::get));
    }
}
