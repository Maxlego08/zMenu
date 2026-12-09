package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.dialog.ZDialogManager;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@code open-actions} and {@code close-actions} of a dialog: open actions run when it is shown, close actions
 * when zMenu sees it leave the screen (a button click that closes it, another dialog or an inventory opened over
 * it, the player leaving). Showing the dialog again while it is on the screen is a refresh and runs neither.
 */
public class DialogActionsTest extends MenuRuntimeTestBase {

    private final List<File> dialogFiles = new ArrayList<>();

    @AfterEach
    public void deleteDialogs() {
        this.dialogFiles.forEach(File::delete);
        this.dialogFiles.clear();
    }

    private static ZDialogManager dialogs() {
        ZDialogManager dialogs = (ZDialogManager) plugin.getDialogManager();
        assertNotNull(dialogs, "dialogs are supported by this server");
        return dialogs;
    }

    private DialogInventory dialog(String name, String afterAction) throws Exception {
        File file = new File(plugin.getDataFolder(), "dialogs/actions_" + name + ".yml");
        file.getParentFile().mkdirs();
        Files.writeString(file.toPath(), "type: notice\nname: \"" + name + "\"\nafter-action: " + afterAction + "\n"
                + "open-actions:\n  - type: message\n    messages: [\"" + name + " opened\"]\n"
                + "close-actions:\n  - type: message\n    messages: [\"" + name + " closed\"]\n");
        this.dialogFiles.add(file);
        return shownAsStub(dialogs().loadInventory(plugin, file));
    }

    /**
     * MockBukkit cannot build a Paper dialog, and its players show none: the dialog is built as a stub, the rest of
     * it is the loaded dialog.
     */
    private static DialogInventory shownAsStub(DialogInventory loaded) {
        Dialog stub = (Dialog) Proxy.newProxyInstance(Dialog.class.getClassLoader(), new Class<?>[]{Dialog.class}, (proxy, method, arguments) -> null);
        return (DialogInventory) Proxy.newProxyInstance(DialogInventory.class.getClassLoader(), new Class<?>[]{DialogInventory.class}, (proxy, method, arguments) -> {
            if (method.getName().equals("buildDialog")) return stub;
            if (method.getName().equals("equals")) return proxy == arguments[0];
            if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
            try {
                return method.invoke(loaded, arguments);
            } catch (InvocationTargetException exception) {
                throw exception.getCause();
            }
        });
    }

    private static void click(Player player, BiConsumer<Player, DialogResponseView> action) {
        dialogs().button(action).accept(player, null);
    }

    @Test
    public void openActionsRunWhenTheDialogIsShownAndCloseActionsWhenAnInventoryOpensOverIt() throws Exception {
        DialogInventory dialog = this.dialog("inventory", "CLOSE");
        PlayerMock player = this.player();
        messages(player);

        dialogs().openDialog(player, dialog);
        assertEquals(List.of("inventory opened"), messages(player));
        assertSame(dialog, dialogs().getActiveDialog(player).orElseThrow());

        this.open(player, this.load("over_dialog", "size: 9\nname: \"Over\"\nitems: {}\n"));
        assertTrue(messages(player).contains("inventory closed"));
        assertFalse(dialogs().getActiveDialog(player).isPresent());
    }

    @Test
    public void aClickThatClosesTheDialogRunsItsCloseActionsOnce() throws Exception {
        DialogInventory dialog = this.dialog("click_close", "CLOSE");
        PlayerMock player = this.player();
        dialogs().openDialog(player, dialog);
        messages(player);

        List<String> during = new ArrayList<>();
        click(player, (clicker, view) -> during.addAll(messages(player)));

        assertEquals(List.of(), during, "the button runs before the close actions");
        assertEquals(List.of("click_close closed"), messages(player));
        assertFalse(dialogs().getActiveDialog(player).isPresent());
    }

    @Test
    public void aClickThatKeepsTheDialogOpenRunsNoCloseActions() throws Exception {
        DialogInventory dialog = this.dialog("click_none", "NONE");
        PlayerMock player = this.player();
        dialogs().openDialog(player, dialog);
        messages(player);

        click(player, (clicker, view) -> {
        });

        assertEquals(List.of(), messages(player));
        assertSame(dialog, dialogs().getActiveDialog(player).orElseThrow());
    }

    @Test
    public void showingTheDialogAgainWhileItIsOnTheScreenIsARefresh() throws Exception {
        DialogInventory dialog = this.dialog("refresh", "NONE");
        PlayerMock player = this.player();
        dialogs().openDialog(player, dialog);
        messages(player);

        dialogs().openDialog(player, dialog);

        assertEquals(List.of(), messages(player));
    }

    @Test
    public void aClickThatOpensAnotherDialogClosesTheFirstBeforeTheSecondOpens() throws Exception {
        DialogInventory first = this.dialog("first", "CLOSE");
        DialogInventory second = this.dialog("second", "CLOSE");
        PlayerMock player = this.player();
        dialogs().openDialog(player, first);
        messages(player);

        click(player, (clicker, view) -> dialogs().openDialog(clicker, second));

        assertEquals(List.of("first closed", "second opened"), messages(player));
        assertSame(second, dialogs().getActiveDialog(player).orElseThrow());
    }

    @Test
    public void aClickThatOpensTheSameDialogAgainClosesAndOpensIt() throws Exception {
        DialogInventory dialog = this.dialog("again", "CLOSE");
        PlayerMock player = this.player();
        dialogs().openDialog(player, dialog);
        messages(player);

        click(player, (clicker, view) -> dialogs().openDialog(clicker, dialog));

        assertEquals(List.of("again closed", "again opened"), messages(player));
        assertSame(dialog, dialogs().getActiveDialog(player).orElseThrow());
    }

    @Test
    public void closeActionsRunWhenThePlayerLeaves() throws Exception {
        DialogInventory dialog = this.dialog("quit", "CLOSE");
        PlayerMock player = this.player();
        dialogs().openDialog(player, dialog);
        messages(player);

        player.disconnect();

        assertEquals(List.of("quit closed"), messages(player));
    }
}
