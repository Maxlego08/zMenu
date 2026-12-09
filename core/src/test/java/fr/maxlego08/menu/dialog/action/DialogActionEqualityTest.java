package fr.maxlego08.menu.dialog.action;

import fr.maxlego08.menu.api.dialog.option.ActionButtonRecord;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

public class DialogActionEqualityTest {

    @Test
    public void staticActionsWithTheSameTextAreEqual() {
        assertEquals(new ZStaticOpenUrlDialogAction("https://groupez.dev"), new ZStaticOpenUrlDialogAction("https://groupez.dev"));
        assertEquals(new ZStaticOpenUrlDialogAction("https://groupez.dev").hashCode(), new ZStaticOpenUrlDialogAction("https://groupez.dev").hashCode());
        assertEquals(new ZStaticRunCommandDialogAction("/spawn"), new ZStaticRunCommandDialogAction("/spawn"));
        assertEquals(new ZStaticSuggestCommandDialogAction("/msg "), new ZStaticSuggestCommandDialogAction("/msg "));
        assertEquals(new ZStaticCopyToClipBoardDialogAction("text"), new ZStaticCopyToClipBoardDialogAction("text"));
        assertEquals(new ZStaticOpenFileDialogAction("logs"), new ZStaticOpenFileDialogAction("logs"));
    }

    @Test
    public void staticActionsDifferByTextAndByKind() {
        assertNotEquals(new ZStaticOpenUrlDialogAction("https://groupez.dev"), new ZStaticOpenUrlDialogAction("https://docs.groupez.dev"));
        assertNotEquals(new ZStaticRunCommandDialogAction("/spawn"), new ZStaticSuggestCommandDialogAction("/spawn"));
    }

    @Test
    public void customClickActionsWithTheSameSettingsAreEqual() {
        ZCustomClickDialogAction first = new ZCustomClickDialogAction("confirm", List.of(), 2, null, Map.of("name", true));
        ZCustomClickDialogAction second = new ZCustomClickDialogAction("confirm", List.of(), 2, null, Map.of("name", true));
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, new ZCustomClickDialogAction("cancel", List.of(), 2, null, Map.of("name", true)));
    }

    @Test
    public void actionButtonsLoadedTwiceAreEqual() {
        ActionButtonRecord first = new ActionButtonRecord("<green>Yes", "", 150, new ZStaticRunCommandDialogAction("/spawn"));
        ActionButtonRecord second = new ActionButtonRecord("<green>Yes", "", 150, new ZStaticRunCommandDialogAction("/spawn"));
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }
}
