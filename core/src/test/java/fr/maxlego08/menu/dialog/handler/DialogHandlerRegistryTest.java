package fr.maxlego08.menu.dialog.handler;

import fr.maxlego08.menu.api.dialog.handler.DialogHandlers;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.dialog.canvas.CanvasTestSupport;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DialogHandlerRegistryTest {

    @BeforeAll
    static void logger() {
        CanvasTestSupport.installLogger();
    }

    private static <T> T stub(Class<T> type, Map<String, Object> answers) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (instance, method, arguments) -> {
            if (method.getName().equals("equals")) return instance == arguments[0];
            if (method.getName().equals("hashCode")) return System.identityHashCode(instance);
            return answers.get(method.getName());
        }));
    }

    private static Plugin plugin(String name) {
        return stub(Plugin.class, Map.of("getName", name));
    }

    private static Interactions.Origin origin(String dialogName) {
        return new Interactions.Origin(stub(Player.class, Map.of()), stub(DialogInventory.class, Map.of()), dialogName, OpenData.empty(), key -> null);
    }

    private static Interactions.Click click(String dialogName, String element) {
        return new Interactions.Click(origin(dialogName), element, null, null);
    }

    @Test
    public void aRelativeNameIsTheDialogOfThePluginAndNamesAreReadInAnyCase() {
        DialogHandlerRegistry registry = new DialogHandlerRegistry();
        List<String> calls = new ArrayList<>();
        registry.of(plugin("MyHomes")).onClick("homes", "Go", click -> calls.add("own"));
        registry.of(plugin("Other")).onClick("zmenu:shop", "buy", click -> calls.add("zmenu"));

        registry.click(click("myhomes:HOMES", "go"));
        registry.click(click("zMenu:shop", "BUY"));
        registry.click(click("other:homes", "go"));

        assertEquals(List.of("own", "zmenu"), calls);
        assertTrue(registry.hasClick("MyHomes:homes", "go"));
        assertFalse(registry.hasClick("MyHomes:homes", "delete"));
    }

    @Test
    public void handlersRunInOrderAndAFailingOneDoesNotStopTheOthers() {
        DialogHandlerRegistry registry = new DialogHandlerRegistry();
        List<String> calls = new ArrayList<>();
        DialogHandlers handlers = registry.of(plugin("MyHomes"));
        handlers.onClick("homes", "go", click -> calls.add("first"))
                .onClick("homes", "go", click -> {
                    throw new IllegalStateException("on purpose");
                })
                .onClick("homes", "go", click -> {
                    calls.add("third");
                    click.cancel();
                });

        Interactions.Click click = click("MyHomes:homes", "go");
        registry.click(click);

        assertEquals(List.of("first", "third"), calls);
        assertTrue(click.isCancelled());
    }

    @Test
    public void changesAndResponsesAreBoundByKeyAndButton() {
        DialogHandlerRegistry registry = new DialogHandlerRegistry();
        DialogHandlers handlers = registry.of(plugin("MyHomes"));
        handlers.onChange("homes", "sort", change -> {
            if ("name".equals(change.value())) change.reject();
        });
        handlers.onResponse("homes", "close", response -> response.cancel());

        Interactions.Change byName = new Interactions.Change(origin("myhomes:homes"), "sort", "sort", "world", "name");
        Interactions.Change byWorld = new Interactions.Change(origin("myhomes:homes"), null, "sort", "name", "world");
        Interactions.Response close = new Interactions.Response(origin("myhomes:homes"), "close", Map.of("note", "x"));
        Interactions.Response other = new Interactions.Response(origin("myhomes:homes"), "save", Map.of());
        registry.change(byName);
        registry.change(byWorld);
        registry.response(close);
        registry.response(other);

        assertTrue(byName.isRejected());
        assertFalse(byWorld.isRejected());
        assertTrue(close.isCancelled());
        assertFalse(other.isCancelled());
    }

    @Test
    public void aPluginLosesItsHandlersWhenRemoved() {
        DialogHandlerRegistry registry = new DialogHandlerRegistry();
        Plugin homes = plugin("MyHomes");
        Plugin other = plugin("Other");
        registry.of(homes).onClick("homes", "go", click -> {
        });
        registry.of(other).onClick("myhomes:homes", "delete", click -> {
        });

        registry.remove(homes);

        assertFalse(registry.hasClick("myhomes:homes", "go"));
        assertTrue(registry.hasClick("myhomes:homes", "delete"));
        registry.of(other).clear();
        assertFalse(registry.hasClick("myhomes:homes", "delete"));
    }
}
