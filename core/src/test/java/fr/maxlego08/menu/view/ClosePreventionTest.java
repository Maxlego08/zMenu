package fr.maxlego08.menu.view;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ClosePreventionTest {

    @Test
    public void tooManyClosesInAShortTimeCloseTheMenu() {
        ClosePrevention prevention = new ClosePrevention();
        for (int close = 0; close < ClosePrevention.MAX_CLOSES; close++) assertTrue(prevention.onPlayerClose(1000L + close));
        assertFalse(prevention.onPlayerClose(1100L));
    }

    @Test
    public void closesSpreadOverTimeNeverCloseIt() {
        ClosePrevention prevention = new ClosePrevention();
        long step = ClosePrevention.PERIOD_MILLIS / ClosePrevention.MAX_CLOSES;
        for (int close = 0; close < 100; close++) assertTrue(prevention.onPlayerClose(close * step), "close " + close);
    }

    @Test
    public void anAllowedCloseGoesThrough() {
        ClosePrevention prevention = new ClosePrevention();
        assertFalse(prevention.isCloseAllowed());
        prevention.allowClose();
        assertTrue(prevention.isCloseAllowed());
        assertFalse(prevention.onPlayerClose(1000L));
    }
}
