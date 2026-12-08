package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.canvas.CanvasBuilder;
import fr.maxlego08.menu.api.dialog.canvas.CanvasElement;
import fr.maxlego08.menu.api.dialog.canvas.CanvasElementLoader;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.CanvasRenderContext;
import fr.maxlego08.menu.api.dialog.canvas.CanvasSections;
import fr.maxlego08.menu.api.dialog.canvas.CanvasVariants;
import fr.maxlego08.menu.api.dialog.canvas.widget.AbstractCanvasWidget;
import fr.maxlego08.menu.api.dialog.canvas.widget.CanvasWidget;
import fr.maxlego08.menu.api.dialog.canvas.widget.CanvasWidgetSettings;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.event.CanvasStateChangeEvent;
import fr.maxlego08.menu.api.event.MenuOpenEvent;
import fr.maxlego08.menu.api.exception.DialogException;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenCause;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.dialog.ZDialogManager;
import io.papermc.paper.dialog.Dialog;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A widget written by an addon on the API base: it reads the shared keys, keeps its value in the canvas state,
 * announces its changes, runs {@code on-change}, redraws the dialog and lists its problems like the built-in ones.
 */
public class AddonWidgetTest extends MenuRuntimeTestBase {

    private final List<String> calls = new ArrayList<>();
    private File dialogFile;
    private Listener listener;
    private PlayerMock player;
    private DialogInventory dialog;

    private static ZDialogManager dialogs() {
        ZDialogManager dialogs = (ZDialogManager) plugin.getDialogManager();
        assertNotNull(dialogs, "dialogs are supported by this server");
        return dialogs;
    }

    @BeforeEach
    public void dialog() throws Exception {
        this.listener = new Listener() {
            @EventHandler
            public void onChange(CanvasStateChangeEvent event) {
                AddonWidgetTest.this.calls.add("change " + event.getChange().key() + " " + event.getChange().previous() + ">" + event.getChange().value());
            }

            @EventHandler
            public void onOpen(MenuOpenEvent event) {
                if (event.getCause() != OpenCause.REFRESH) return;
                AddonWidgetTest.this.calls.add("redraw");
                event.setCancelled(true);
            }
        };
        server.getPluginManager().registerEvents(this.listener, plugin);

        this.dialogFile = new File(plugin.getDataFolder(), "dialogs/addon_widget_test.yml");
        this.dialogFile.getParentFile().mkdirs();
        Files.writeString(this.dialogFile.toPath(), "type: notice\nname: \"Addon widget\"\n");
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
        assertEquals(OpenResult.OPENED, dialogs().open(MenuOpenRequest.builder(this.player, this.dialog).build()));
        messages(this.player);
    }

    @AfterEach
    public void cleanUp() {
        HandlerList.unregisterAll(this.listener);
        if (this.dialogFile != null) this.dialogFile.delete();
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

    private static CounterWidget load(String yaml) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(yaml);
        ConfigurationSection section = configuration.getConfigurationSection("elements.counter");
        assertNotNull(section);
        return assertInstanceOf(CounterWidget.class, new CounterLoader().load(plugin, "counter", section, "dialogs/addon.yml"));
    }

    @Test
    public void aClickChangesTheValueRunsOnChangeAndRedraws() throws Exception {
        CounterWidget counter = load("""
                elements:
                  counter:
                    type: "addon:counter"
                    key: amount
                    default: "2"
                    max: 3
                    on-change:
                      - type: message
                        messages: ["Amount %previous% > %value%"]
                """);
        CanvasRenderContext context = this.context();
        assertEquals("2", counter.value(context));

        this.press(counter.increment(context));

        assertEquals("3", counter.value(this.context()));
        assertEquals(List.of("change amount 2>3", "redraw"), this.calls);
        assertTrue(messages(this.player).stream().anyMatch(message -> message.contains("Amount 2 > 3")));
        assertNull(counter.increment(this.context()), "no click past the max");
    }

    @Test
    public void aDisabledWidgetTakesNoClick() throws Exception {
        CounterWidget counter = load("""
                elements:
                  counter:
                    type: "addon:counter"
                    enabled: "1 > 2"
                """);
        assertNull(counter.increment(this.context()));
    }

    @Test
    public void theSharedKeysFailLikeTheBuiltInWidgets() {
        DialogException badKey = assertThrows(DialogException.class, () -> load("elements:\n  counter:\n    type: addon:counter\n    key: \"a.b\"\n"));
        assertEquals("The canvas element counter of dialogs/addon.yml needs a key without spaces, dots or placeholders, and not dialog", badKey.getMessage());
        DialogException unknown = assertThrows(DialogException.class, () -> load("elements:\n  counter:\n    type: addon:counter\n    colour: red\n"));
        assertTrue(unknown.getMessage().startsWith("The canvas element counter of dialogs/addon.yml has the unknown key colour"), unknown.getMessage());
    }

    @Test
    public void itListsItsProblemsLikeTheBuiltInWidgets() throws Exception {
        CanvasWidget counter = load("elements:\n  counter:\n    type: addon:counter\n    x: 90\n");
        assertEquals(List.of("the counter goes past the right edge of the canvas (to x 130, the canvas is 100 wide)"), counter.problems(100, 50));
        assertEquals(List.of(), counter.problems(200, 50));
    }

    /**
     * A counter from 1 to {@code max}: a click adds one.
     */
    private static final class CounterWidget extends AbstractCanvasWidget {

        private static final int WIDTH = 40;
        private final int max;

        private CounterWidget(@NotNull CanvasWidgetSettings settings, int max) {
            super(settings);
            this.max = max;
        }

        ClickEvent increment(@NotNull CanvasRenderContext context) {
            int amount = Integer.parseInt(this.value(context));
            return amount >= this.max ? null : this.change(context, String.valueOf(amount + 1));
        }

        @Override
        public void collectVariants(@NotNull CanvasVariants variants) {
            variants.text("default", this.settings.y());
            variants.area(this.settings.y(), WIDTH, 12);
        }

        @Override
        public void render(@NotNull CanvasRenderContext context, @NotNull CanvasBuilder builder) {
            String value = this.value(context);
            builder.text(this.text(context, "<white>%value%", value), "default", this.settings.x(), this.settings.y());
            builder.area(this.settings.x(), this.settings.y(), WIDTH, 12, this.increment(context), this.hover(context, value));
        }

        @Override
        public void serialize(@NotNull ConfigurationSection section) {
            this.settings.serialize(section, "addon:counter", "1");
            section.set("max", this.max);
        }

        @Override
        public @NotNull List<String> problems(int canvasWidth, int canvasHeight) {
            return outside(this.settings.x() + WIDTH, this.settings.y() + 12, canvasWidth, canvasHeight, "the counter");
        }
    }

    private static final class CounterLoader implements CanvasElementLoader {

        private static final Set<String> KEYS = CanvasWidgetSettings.keys("max");

        @Override
        public @NotNull Key key() {
            return Key.key("addon", "counter");
        }

        @Override
        public @NotNull CanvasElement load(@NotNull MenuPlugin plugin, @NotNull String name, @NotNull ConfigurationSection section, @NotNull String source) {
            CanvasSections.rejectUnknownKeys(section, KEYS, name, source);
            int max = section.contains("max") ? CanvasSections.requireInt(section, "max", name, source) : 10;
            return new CounterWidget(CanvasWidgetSettings.read(plugin, name, section, source, "1"), max);
        }
    }
}
