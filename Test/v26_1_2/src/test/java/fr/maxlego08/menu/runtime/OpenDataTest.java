package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.CanvasStateService;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenCause;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import fr.maxlego08.menu.dialog.ZDialogManager;
import io.papermc.paper.dialog.Dialog;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The values given to one opening ({@link OpenData}): read as {@code %open_<key>%}, shown as written, kept by pages,
 * refreshes and the history, given by the {@code inventory} and {@code dialog} actions, read outside the menu as
 * {@code %zmenu_open_<key>%}, and the initial canvas state of a dialog.
 */
public class OpenDataTest extends MenuRuntimeTestBase {

    private Menu main;
    private Menu target;
    private File dialogFile;

    @BeforeEach
    public void menus() throws IOException {
        this.target = this.load("od_target", "size: 18\nname: \"Target %open_target%\"\nitems:\n"
                + "  first:\n    slot: 0\n" + item("STONE")
                + "  second:\n    slot: 0\n    page: 2\n" + item("DIAMOND")
                + "  next:\n    type: NEXT\n    slot: 17\n    is-permanent: true\n" + item("SPECTRAL_ARROW")
                + "  back:\n    type: BACK\n    slot: 10\n    is-permanent: true\n" + item("BARRIER"));
        this.main = this.load("od_main", "size: 9\nname: \"Main %open_origin%\"\nitems:\n"
                + "  go:\n    slot: 0\n" + item("CHEST")
                + "    actions:\n      - type: inventory\n        inventory: runtime_od_target\n        data:\n          target: \"%player%\"\n");
    }

    @AfterEach
    public void deleteDialog() {
        if (this.dialogFile != null) this.dialogFile.delete();
    }

    private static String title(PlayerMock player) {
        return PlainTextComponentSerializer.plainText().serialize(player.getOpenInventory().title());
    }

    private void open(PlayerMock player, Menu menu, OpenData data) {
        assertEquals(OpenResult.OPENED, this.manager.open(MenuOpenRequest.builder(player, menu).data(data).build()));
        this.ticks(2L);
    }

    @Test
    public void aValueIsReadInTheMenuAndShownAsWritten() {
        PlayerMock player = this.player();

        this.open(player, this.target, OpenData.of(Map.of("target", "%server_ip%<red>Steve")));

        assertEquals("Target %server_ip%<red>Steve", title(player));
        assertEquals("%server_ip%<red>Steve", this.manager.session(player).data().value("target"));
    }

    @Test
    public void anUnknownKeyStaysAsWritten() {
        PlayerMock player = this.player();

        this.open(player, this.target, OpenData.of(Map.of("other", "x")));

        assertEquals("Target %open_target%", title(player));
    }

    @Test
    public void anotherPageKeepsTheValues() {
        PlayerMock player = this.player();
        this.open(player, this.target, OpenData.of(Map.of("target", "Alex")));

        this.click(player, 17);

        assertEquals(2, view(player).getPage());
        assertEquals("Target Alex", title(player));
        assertEquals("Alex", this.manager.session(player).data().value("target"));
    }

    @Test
    public void theInventoryActionGivesItsDataAndBackRestoresThePreviousOne() {
        PlayerMock player = this.player();
        this.open(player, this.main, OpenData.of(Map.of("origin", "spawn")));
        assertEquals("Main spawn", title(player));

        this.click(player, 0);
        assertSame(this.target, view(player).getMenuInventory());
        assertEquals("Target " + player.getName(), title(player));
        MenuHistory.Entry entry = this.manager.session(player).history().last().orElseThrow();
        assertEquals("spawn", entry.data().value("origin"));

        this.click(player, 10);
        assertSame(this.main, view(player).getMenuInventory());
        assertEquals("Main spawn", title(player));
    }

    @Test
    public void theValuesOfTheMenuThePlayerSeesAreReadOutsideIt() {
        PlayerMock player = this.player();
        this.open(player, this.target, OpenData.of(Map.of("target", "Alex")));

        assertEquals("Alex", this.manager.getPlaceholderService().resolve("open_target", player).asText());
        assertEquals("", this.manager.getPlaceholderService().resolve("open_missing", player).asText());
    }

    private static ZDialogManager dialogs() {
        ZDialogManager dialogs = (ZDialogManager) plugin.getDialogManager();
        assertNotNull(dialogs, "dialogs are supported by this server");
        return dialogs;
    }

    /**
     * MockBukkit cannot build a Paper dialog: the dialog is built as a stub, the rest of it is the loaded dialog.
     */
    private DialogInventory dialog() throws Exception {
        this.dialogFile = new File(plugin.getDataFolder(), "dialogs/open_data.yml");
        this.dialogFile.getParentFile().mkdirs();
        Files.writeString(this.dialogFile.toPath(), "type: notice\nname: \"Open data\"\n");
        DialogInventory loaded = dialogs().loadInventory(plugin, this.dialogFile);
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

    @Test
    public void aDialogKeepsItsValuesAndWritesItsInitialStateOnlyWhenOpened() throws Exception {
        CanvasManager canvasManager = plugin.getCanvasManager();
        assertNotNull(canvasManager, "canvases are supported by this server");
        CanvasStateService states = canvasManager.getStateService();
        DialogInventory dialog = this.dialog();
        String reference = ZDialogManager.reference(dialog);
        PlayerMock player = this.player();
        this.open(player, this.main);
        MenuHistory history = this.manager.session(player).historyForNextMenu();
        OpenData data = OpenData.builder().value("target", "Alex").state("tab", "homes").build();

        assertEquals(OpenResult.OPENED, dialogs().open(MenuOpenRequest.builder(player, dialog).history(history).data(data).build()));

        assertSame(dialog, this.manager.session(player).currentMenu().orElseThrow());
        assertEquals("Alex", this.manager.session(player).data().value("target"));
        assertEquals(List.of(this.main), this.manager.session(player).history().menus());
        assertEquals("homes", states.get(player.getUniqueId(), reference, "tab"));

        states.set(player.getUniqueId(), reference, "tab", "settings", CanvasStateService.Keep.OPEN);
        states.markReopen(player.getUniqueId(), reference);
        dialogs().open(MenuOpenRequest.builder(player, dialog).history(history).data(data).cause(OpenCause.REFRESH).build());

        assertEquals("settings", states.get(player.getUniqueId(), reference, "tab"));
        assertEquals("Alex", this.manager.session(player).data().value("target"));
    }
}
