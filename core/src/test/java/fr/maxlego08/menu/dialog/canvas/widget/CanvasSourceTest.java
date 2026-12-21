package fr.maxlego08.menu.dialog.canvas.widget;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.canvas.CanvasBuilder;
import fr.maxlego08.menu.api.dialog.canvas.CanvasElement;
import fr.maxlego08.menu.api.dialog.canvas.CanvasLayoutable;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.CanvasRenderContext;
import fr.maxlego08.menu.api.dialog.canvas.CanvasStateService;
import fr.maxlego08.menu.api.dialog.canvas.CanvasVariants;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasEntry;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasListQuery;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasListSource;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasPage;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasPagedSource;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasSource;
import fr.maxlego08.menu.api.dialog.canvas.widget.CanvasWidgetPart;
import fr.maxlego08.menu.api.dialog.canvas.widget.CanvasWidgetSettings;
import fr.maxlego08.menu.api.dialog.canvas.widget.PageNavigation;
import fr.maxlego08.menu.api.text.Placeholders;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CanvasSourceTest {

    private static final Key HOMES = Key.key("test", "homes");

    private final Map<Key, CanvasSource> sources = new HashMap<>();
    private final List<String> drawn = new ArrayList<>();
    private final List<String> texts = new ArrayList<>();
    private final List<CanvasListQuery> queries = new ArrayList<>();

    private Object stub(Class<?> type) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, arguments) -> {
            String name = method.getName();
            if (name.equals("hashCode")) return System.identityHashCode(proxy);
            if (name.equals("equals")) return proxy == arguments[0];
            if (name.equals("toString")) return type.getSimpleName();
            if (name.equals("parse") && arguments != null && arguments.length == 2 && arguments[1] instanceof String text) {
                return text.replace("%server_ip%", "1.2.3.4");
            }
            if (name.equals("get") && arguments != null && arguments.length == 1 && arguments[0] instanceof Key key) {
                return Optional.ofNullable(this.sources.get(key));
            }
            if (name.equals("text") && arguments != null && arguments.length > 0) this.texts.add(String.valueOf(arguments[0]));
            Class<?> returned = method.getReturnType();
            if (returned.isInstance(proxy)) return proxy;
            if (returned == Optional.class) return Optional.empty();
            if (returned == boolean.class) return false;
            if (returned == int.class) return 0;
            if (returned == double.class) return 0D;
            if (returned.isInterface()) return this.stub(returned);
            return null;
        });
    }

    private MenuPlugin plugin() {
        return (MenuPlugin) this.stub(MenuPlugin.class);
    }

    private CanvasRenderContext context(MenuPlugin plugin) {
        return new CanvasRenderContext(plugin, (CanvasManager) this.stub(CanvasManager.class), null, null, null, new Placeholders(), null);
    }

    private CanvasBuilder builder() {
        return (CanvasBuilder) this.stub(CanvasBuilder.class);
    }

    private static CanvasWidgetSettings settings(String name, String defaultValue) {
        return new CanvasWidgetSettings(name, name, defaultValue, CanvasStateService.Keep.OPEN, 0, 0, null, List.of(), true, List.of());
    }

    private static PageNavigation navigation() {
        return new PageNavigation(new PageNavigation.Button(0, 100, 20, 10, null, null, null, "default"),
                new PageNavigation.Button(30, 100, 20, 10, null, null, null, "default"), null);
    }

    private ListWidget list(MenuPlugin plugin, String page, int perPage, String filter, String emptyText) {
        return new ListWidget(settings("homes", page), navigation(), List.of(), null, HOMES, plugin, ",", perPage, 1, 100, 10, 0, new Recorder(),
                emptyText, "default", filter, "%entry%");
    }

    private CanvasListSource listSource(Function<CanvasListQuery, List<CanvasEntry>> entries) {
        return new CanvasListSource() {
            @Override
            public @NotNull Key key() {
                return HOMES;
            }

            @Override
            public @NotNull List<CanvasEntry> entries(@NotNull CanvasListQuery query) {
                CanvasSourceTest.this.queries.add(query);
                return entries.apply(query);
            }
        };
    }

    private static List<CanvasEntry> homes(String... names) {
        List<CanvasEntry> entries = new ArrayList<>();
        for (String name : names) entries.add(CanvasEntry.builder(name).field("world", "%server_ip%").build());
        return entries;
    }

    @Test
    public void aListShowsThePageOfItsSourceWithRawFieldsAndAsksItOncePerDrawing() {
        this.sources.put(HOMES, this.listSource(query -> homes("base", "farm", "mine", "nether", "end")));
        MenuPlugin plugin = this.plugin();
        ListWidget list = this.list(plugin, "2", 2, null, null);
        CanvasRenderContext context = this.context(plugin);

        list.render(context, this.builder());
        list.renderOverlay(context, this.builder());

        assertEquals(List.of("mine|%server_ip%|3", "nether|%server_ip%|4", "overlay mine", "overlay nether"), this.drawn);
        assertEquals(1, this.queries.size());
        assertEquals(2, this.queries.getFirst().page());
        assertEquals(2, this.queries.getFirst().perPage());
        assertTrue(list.problems(500, 500).isEmpty());
    }

    @Test
    public void aListFiltersTheEntriesOfItsSource() {
        this.sources.put(HOMES, this.listSource(query -> homes("base", "farm", "mine", "harbour")));
        MenuPlugin plugin = this.plugin();
        ListWidget list = this.list(plugin, "1", 5, "AR", null);

        list.render(this.context(plugin), this.builder());

        assertEquals(List.of("farm|%server_ip%|1", "harbour|%server_ip%|2"), this.drawn);
        assertEquals("ar", this.queries.getFirst().filter());
    }

    @Test
    public void aPagedSourceIsAskedForTheLastPageWhenThePageIsTooFar() {
        List<Integer> pages = new ArrayList<>();
        this.sources.put(HOMES, new CanvasPagedSource() {
            @Override
            public @NotNull Key key() {
                return HOMES;
            }

            @Override
            public @NotNull CanvasPage page(@NotNull CanvasListQuery query) {
                pages.add(query.page());
                int first = (query.page() - 1) * query.perPage();
                List<CanvasEntry> entries = new ArrayList<>();
                for (int index = first; index < Math.min(10, first + query.perPage()); index++) entries.add(CanvasEntry.of("home" + index));
                return new CanvasPage(entries, 10);
            }
        });
        MenuPlugin plugin = this.plugin();
        ListWidget list = this.list(plugin, "9", 3, null, null);

        list.render(this.context(plugin), this.builder());

        assertEquals(List.of(9, 4), pages);
        assertEquals(List.of("home9|%entry_world%|10"), this.drawn);
    }

    @Test
    public void aFailingSourceDrawsTheEmptyText() {
        this.sources.put(HOMES, this.listSource(query -> {
            throw new IllegalStateException("broken");
        }));
        MenuPlugin plugin = this.plugin();
        ListWidget list = this.list(plugin, "1", 3, null, "Nothing");

        list.render(this.context(plugin), this.builder());

        assertTrue(this.drawn.isEmpty());
        assertTrue(this.texts.stream().anyMatch(text -> text.contains("Nothing")), this.texts.toString());
    }

    @Test
    public void anUnknownSourceIsAProblem() {
        ListWidget list = this.list(this.plugin(), "1", 3, null, null);
        assertTrue(list.problems(500, 500).getFirst().contains("test:homes is not registered"), list.problems(500, 500).toString());
    }

    @Test
    public void aDropdownTakesItsOptionsFromASourceWithRawLabels() {
        this.sources.put(HOMES, this.listSource(query -> List.of(CanvasEntry.builder("fr").field("label", "<red>Français").build(), CanvasEntry.of("en"))));
        MenuPlugin plugin = this.plugin();
        DropdownWidget dropdown = new DropdownWidget(settings("language", ""), List.of(), HOMES, plugin, 100, 14, "widgets/dropdown", "widgets/dropdown",
                null, 3, CanvasWidgetPart.NONE, 12, 4, "<", ">", "default", CanvasWidgetPart.NONE, CanvasWidgetPart.NONE, CanvasWidgetPart.NONE);
        CanvasRenderContext context = this.context(plugin);

        List<DropdownWidget.Option> options = dropdown.options(context);
        dropdown.options(context);

        assertEquals(List.of("fr", "en"), options.stream().map(DropdownWidget.Option::id).toList());
        assertEquals("\\<red>Français", options.getFirst().label());
        assertEquals("en", options.get(1).label());
        assertEquals(1, this.queries.size());
        assertTrue(dropdown.problems(500, 500).isEmpty());

        assertEquals("", dropdown.current(options, "").label());
        assertFalse(options.contains(dropdown.current(options, "")));
        assertEquals(options.get(1), dropdown.current(options, "en"));
    }

    private final class Recorder implements CanvasElement, CanvasLayoutable {

        @Override
        public @NotNull String name() {
            return "row";
        }

        @Override
        public void collectVariants(@NotNull CanvasVariants variants) {
        }

        @Override
        public void serialize(@NotNull ConfigurationSection section) {
        }

        @Override
        public void render(@NotNull CanvasRenderContext context, @NotNull CanvasBuilder builder) {
            CanvasSourceTest.this.drawn.add(context.resolve("%entry%") + "|" + context.resolve("%entry_world%") + "|" + context.resolve("%number%"));
        }

        @Override
        public void renderOverlay(@NotNull CanvasRenderContext context, @NotNull CanvasBuilder builder) {
            CanvasSourceTest.this.drawn.add("overlay " + context.scope().entry().map(CanvasEntry::id).orElse("?"));
        }

        @Override
        public int preferredWidth(@NotNull Function<String, Optional<ResolvedGlyph>> glyphs) {
            return 100;
        }

        @Override
        public int preferredHeight(@NotNull Function<String, Optional<ResolvedGlyph>> glyphs) {
            return 10;
        }

        @Override
        public @NotNull CanvasElement placed(int x, int y, int width, int height) {
            return this;
        }
    }
}
