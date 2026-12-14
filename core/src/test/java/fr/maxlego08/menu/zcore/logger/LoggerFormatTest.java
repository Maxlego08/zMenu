package fr.maxlego08.menu.zcore.logger;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoggerFormatTest {

    @Test
    void aMessageWithoutArgumentsIsKeptAsWritten() {
        assertEquals("Get 23.5% discount", Logger.format("Get 23.5% discount"));
        assertEquals("read  from %canvas_xp%, which is not a number", Logger.format("read  from %canvas_xp%, which is not a number"));
        assertEquals("50%s and %n stay", Logger.format("50%s and %n stay"));
    }

    @Test
    void argumentsFillTheirPatterns() {
        assertEquals("Loaded 3 menus", Logger.format("Loaded %s menus", 3));
    }

    @Test
    void aMessageThatCannotBeFormattedKeepsItsArguments() {
        assertEquals("100% of %d [x]", Logger.format("100% of %d", "x"));
    }
}
