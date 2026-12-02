package fr.maxlego08.menu.common.utils;

import fr.maxlego08.menu.common.utils.builder.TimerBuilder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TimerBuilderTest {

    @Test
    public void theUnitsAreNamedPlaceholders() {
        assertEquals("05 seconds", TimerBuilder.getStringTime(5));
        assertEquals("01 second", TimerBuilder.getStringTime(1));
        assertEquals("01 minute 05 seconds", TimerBuilder.getStringTime(65));
        assertEquals("02 hours 03 minutes 04 seconds", TimerBuilder.getStringTime(2 * 3600 + 3 * 60 + 4));
        assertEquals("03 days 04 hours 05 minutes 06 seconds", TimerBuilder.getStringTime(3 * 86400 + 4 * 3600 + 5 * 60 + 6));
    }

    @Test
    public void zeroUnitsAreLeftOut() {
        assertEquals("01 hour", TimerBuilder.getStringTime(3600));
        assertEquals("01 hour 05 seconds", TimerBuilder.getStringTime(3605));
    }

    @Test
    public void theSimpleFormatKeepsEveryUnit() {
        assertEquals("01:02:05", TimerBuilder.getFormatSimple(3725));
        assertEquals("00:00:00", TimerBuilder.getFormatSimple(0));
    }
}
