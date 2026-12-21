package fr.maxlego08.menu.zcore.utils;

import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.ClickEvent.Action;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZOpenLinkTest {

    @Test
    void theClickDoesTheConfiguredAction() {
        assertEquals(ClickEvent.openUrl("https://groupez.dev"), ZOpenLink.clickEvent(Action.OPEN_URL, "https://groupez.dev"));
        assertEquals(ClickEvent.runCommand("/spawn"), ZOpenLink.clickEvent(Action.RUN_COMMAND, "/spawn"));
        assertEquals(ClickEvent.suggestCommand("/msg "), ZOpenLink.clickEvent(Action.SUGGEST_COMMAND, "/msg "));
        assertEquals(ClickEvent.copyToClipboard("code"), ZOpenLink.clickEvent(Action.COPY_TO_CLIPBOARD, "code"));
    }

    @Test
    void actionsAChatClickCannotDoAreNotSupported() {
        assertTrue(ZOpenLink.isSupported(Action.COPY_TO_CLIPBOARD));
        assertFalse(ZOpenLink.isSupported(Action.OPEN_FILE));
        assertFalse(ZOpenLink.isSupported(Action.CHANGE_PAGE));
    }
}
