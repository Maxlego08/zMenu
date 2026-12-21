package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.dialog.builder.DialogBuilder;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.CanvasRenderContext;
import fr.maxlego08.menu.api.dialog.canvas.CanvasStateService;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasEntry;
import fr.maxlego08.menu.api.dialog.handler.CanvasClick;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.event.CanvasClickEvent;
import fr.maxlego08.menu.api.event.CanvasStateChangeEvent;
import fr.maxlego08.menu.api.event.DialogResponseEvent;
import fr.maxlego08.menu.api.event.MenuOpenEvent;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenCause;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.dialog.ZDialogManager;
import fr.maxlego08.menu.dialog.canvas.state.CanvasStateAction;
import fr.maxlego08.menu.dialog.canvas.state.CanvasStateActions;
import io.papermc.paper.dialog.Dialog;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The one click path of canvases (event, handlers, actions, redraw), the announced changes of the canvas state and
 * the answers of dialog buttons, with handlers bound by name.
 */
public class DialogHandlersTest extends MenuRuntimeTestBase {

    private final List<String> calls = new ArrayList<>();
    private final List<OpenCause> refreshes = new ArrayList<>();
    private File dialogFile;
    private Plugin homes;
    private Listener listener;
    private boolean cancelClicks;
    private boolean cancelChanges;
    private boolean cancelResponses;
    private PlayerMock player;
    private DialogInventory dialog;

    private static ZDialogManager dialogs() {
        ZDialogManager dialogs = (ZDialogManager) plugin.getDialogManager();
        assertNotNull(dialogs, "dialogs are supported by this server");
        return dialogs;
    }

    @BeforeEach
    public void dialog() throws Exception {
        this.homes = MockBukkit.createMockPlugin("Homes");
        this.listener = new Listener() {
            @EventHandler
            public void onClick(CanvasClickEvent event) {
                DialogHandlersTest.this.calls.add("event " + event.getClick().element());
                event.setCancelled(DialogHandlersTest.this.cancelClicks);
            }

            @EventHandler
            public void onChange(CanvasStateChangeEvent event) {
                DialogHandlersTest.this.calls.add("change event " + event.getChange().key());
                event.setCancelled(DialogHandlersTest.this.cancelChanges);
            }

            @EventHandler
            public void onResponse(DialogResponseEvent event) {
                DialogHandlersTest.this.calls.add("response event " + event.getResponse().button());
                event.setCancelled(DialogHandlersTest.this.cancelResponses);
            }

            @EventHandler
            public void onOpen(MenuOpenEvent event) {
                if (event.getCause() != OpenCause.REFRESH) return;
                DialogHandlersTest.this.refreshes.add(event.getCause());
                event.setCancelled(true);
            }
        };
        server.getPluginManager().registerEvents(this.listener, this.homes);

        this.dialogFile = new File(plugin.getDataFolder(), "dialogs/handlers_test.yml");
        this.dialogFile.getParentFile().mkdirs();
        Files.writeString(this.dialogFile.toPath(), "type: notice\nname: \"Handlers\"\n");
        DialogInventory loaded = dialogs().loadInventory(plugin, this.dialogFile);
        Dialog stub = (Dialog) Proxy.newProxyInstance(Dialog.class.getClassLoader(), new Class<?>[]{Dialog.class}, (proxy, method, arguments) -> null);
        this.dialog = (DialogInventory) Proxy.newProxyInstance(DialogInventory.class.getClassLoader(), new Class<?>[]{DialogInventory.class}, (proxy, method, arguments) -> {
            if (method.getName().equals("buildDialog")) return stub;
            if (method.getName().equals("equals")) return proxy == arguments[0];
            if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
            try {
                return method.invoke(loaded, arguments);
            } catch (InvocationTargetException exception) {
                throw exception.getCause();
            }
        });

        this.player = this.player();
        OpenData data = OpenData.of(Map.of("target", "Alex"));
        assertEquals(OpenResult.OPENED, dialogs().open(MenuOpenRequest.builder(this.player, this.dialog).data(data).build()));
    }

    @AfterEach
    public void cleanUp() {
        HandlerList.unregisterAll(this.listener);
        dialogs().getHandlerRegistry().remove(this.homes);
        if (this.dialogFile != null) this.dialogFile.delete();
    }

    private String dialogName() {
        return dialogs().name(this.dialog);
    }

    private CanvasRenderContext context() {
        CanvasManager canvasManager = plugin.getCanvasManager();
        assertNotNull(canvasManager, "canvases are supported by this server");
        return new CanvasRenderContext(plugin, canvasManager, this.player, this.manager.detachedView(), plugin.getMetaUpdater(), new Placeholders(), this.dialog);
    }

    private void press(ClickEvent click) {
        String payload = ((ClickEvent.Payload.Custom) click.payload()).nbt().string();
        var action = dialogs().getClicks().use(this.player.getUniqueId(), payload);
        assertNotNull(action, "the click is in the player's table");
        action.accept(this.player, null);
        this.ticks(2L);
    }

    @Test
    public void aClickRunsTheEventThenTheHandlersThenTheActions() {
        List<CanvasClick> seen = new ArrayList<>();
        dialogs().handlers(this.homes).onClick(this.dialogName(), "go", click -> {
            this.calls.add("handler");
            seen.add(click);
        });
        CanvasRenderContext context = this.context().withEntry("homes", CanvasEntry.of("base"), 0);

        assertTrue(context.hasClickHandlers("go"));
        assertFalse(context.hasClickHandlers("delete"));
        this.press(context.click("go", clicker -> {
            this.calls.add("actions");
            return false;
        }));

        assertEquals(List.of("event go", "handler", "actions"), this.calls);
        CanvasClick click = seen.getFirst();
        assertEquals("homes", click.list().orElseThrow());
        assertEquals("base", click.entry().orElseThrow().id());
        assertEquals("Alex", click.data().value("target"));
        assertTrue(this.refreshes.isEmpty());
    }

    @Test
    public void aCancelledEventStopsEverything() {
        this.cancelClicks = true;
        dialogs().handlers(this.homes).onClick(this.dialogName(), "go", click -> this.calls.add("handler"));

        this.press(this.context().click("go", clicker -> {
            this.calls.add("actions");
            return true;
        }));

        assertEquals(List.of("event go"), this.calls);
        assertTrue(this.refreshes.isEmpty());
    }

    @Test
    public void aHandlerSkipsTheActionsAndAsksForARedraw() {
        dialogs().handlers(this.homes).onClick(this.dialogName(), "go", click -> {
            click.cancel();
            click.refresh();
        });

        this.press(this.context().click("go", clicker -> {
            this.calls.add("actions");
            return false;
        }));

        assertEquals(List.of("event go"), this.calls);
        assertEquals(List.of(OpenCause.REFRESH), this.refreshes);
    }

    @Test
    public void actionsAskingForARedrawReopenOnce() {
        this.press(this.context().click("go", clicker -> true));

        assertEquals(List.of(OpenCause.REFRESH), this.refreshes);
    }

    @Test
    public void aChangeIsAnnouncedAndCanBeRefused() {
        CanvasManager canvasManager = plugin.getCanvasManager();
        assertNotNull(canvasManager);
        dialogs().handlers(this.homes).onChange(this.dialogName(), "sort", change -> {
            this.calls.add("handler " + change.previous() + ">" + change.value());
            if ("name".equals(change.value())) change.reject();
        });

        assertTrue(canvasManager.change(this.player, this.dialog, "sort", "sort", null, "world"));
        assertFalse(canvasManager.change(this.player, this.dialog, "sort", "sort", "world", "name"));
        this.cancelChanges = true;
        assertFalse(canvasManager.change(this.player, this.dialog, null, "sort", "world", "size"));

        assertEquals(List.of("change event sort", "handler null>world", "change event sort", "handler world>name", "change event sort"), this.calls);
    }

    @Test
    public void aStateActionAnnouncesItsChangeForTheDialogItRunsIn() {
        dialogs().register(this.homes, "handlers_test", () -> DialogBuilder.notice("<gold>Homes").toSection());
        DialogInventory homesDialog = dialogs().getDialog(this.homes, "handlers_test").orElseThrow();
        dialogs().handlers(this.homes).onChange("handlers_test", "sort", change -> {
            this.calls.add("handler " + change.dialogName() + " " + change.value());
            change.reject();
        });
        CanvasStateAction action = new CanvasStateAction(plugin, CanvasStateAction.Operation.SET, null, "sort", "name", List.of(), false, null, null, null,
                CanvasStateService.Keep.OPEN);
        action.setChance(100);
        Placeholders placeholders = new Placeholders();
        placeholders.register(CanvasStateActions.DIALOG_PLACEHOLDER, ZDialogManager.reference(homesDialog));

        action.preExecute(this.manager.context(this.player, homesDialog, placeholders, MenuTrigger.DIALOG));
        this.ticks(2L);

        assertEquals(List.of("change event sort", "handler Homes:handlers_test name"), this.calls);
        CanvasManager canvasManager = plugin.getCanvasManager();
        assertNotNull(canvasManager);
        assertEquals(null, canvasManager.getStateService().get(this.player.getUniqueId(), ZDialogManager.reference(homesDialog), "sort"));
        server.getPluginManager().disablePlugin(this.homes);
    }

    @Test
    public void anAnswerGivesItsInputsAndCanBeCancelled() {
        List<Map<String, String>> inputs = new ArrayList<>();
        dialogs().handlers(this.homes).onResponse(this.dialogName(), "notice", response -> inputs.add(response.inputs()));

        assertTrue(dialogs().respond(this.player, "notice", Map.of("note", "%server_ip%")));
        this.cancelResponses = true;
        assertFalse(dialogs().respond(this.player, "notice", Map.of("note", "again")));

        assertEquals(List.of(Map.of("note", "%server_ip%")), inputs);
        assertEquals(List.of("response event notice", "response event notice"), this.calls);
    }

    @Test
    public void aDisabledPluginLosesItsHandlers() {
        dialogs().handlers(this.homes).onClick(this.dialogName(), "go", click -> this.calls.add("handler"));

        server.getPluginManager().disablePlugin(this.homes);

        assertFalse(this.context().hasClickHandlers("go"));
    }
}
