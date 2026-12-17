package fr.maxlego08.menu.dialog.canvas.widget;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.exception.DialogException;
import fr.maxlego08.menu.api.dialog.canvas.CanvasRenderContext;
import fr.maxlego08.menu.api.dialog.canvas.CanvasStateService;
import fr.maxlego08.menu.api.dialog.canvas.CanvasVariants;
import fr.maxlego08.menu.api.dialog.canvas.GlyphCell;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import fr.maxlego08.menu.api.dialog.canvas.widget.CanvasTextureValues;
import fr.maxlego08.menu.api.dialog.canvas.widget.CanvasWidgetSettings;
import fr.maxlego08.menu.api.text.Placeholders;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CanvasTextureValuesTest {

    private static CanvasTextureValues read(String yaml) throws Exception {
        YamlConfiguration section = new YamlConfiguration();
        section.loadFromString(yaml);
        return CanvasTextureValues.read(section, "tabs", "test.yml");
    }

    private static CanvasRenderContext context(@Nullable String look) {
        MenuPlugin plugin = (MenuPlugin) Proxy.newProxyInstance(MenuPlugin.class.getClassLoader(), new Class<?>[]{MenuPlugin.class},
                (proxy, method, arguments) -> method.getName().equals("parse") ? arguments[1] : null);
        Placeholders placeholders = new Placeholders();
        if (look != null) placeholders.register("canvas_look", look);
        return new CanvasRenderContext(plugin, null, null, null, null, placeholders, null);
    }

    @Test
    void aWidgetWithoutValuesUsesItsTexturesAsWritten() throws Exception {
        CanvasTextureValues values = read("type: tabs");
        assertSame(CanvasTextureValues.NONE, values);
        assertEquals(List.of("journal%canvas_look%/tab_on"), values.expand("journal%canvas_look%/tab_on"));
        assertEquals("journal/tab_on", values.fallback("journal/tab_on"));
    }

    @Test
    void eachValueGivesATextureForThePack() throws Exception {
        CanvasTextureValues values = read("texture-values: ['', _midnight]");
        assertEquals(List.of("panel:journal/tab_on@80x16@3", "panel:journal_midnight/tab_on@80x16@3"),
                values.expand("panel:journal%canvas_look%/tab_on@80x16@3"));
        assertEquals(List.of("widgets/knob"), values.expand("widgets/knob"));
        assertEquals(List.of(), values.expand(null));
        assertEquals("journal/knob", values.fallback("journal%canvas_look%/knob"));
    }

    @Test
    void aPlayerSeesWhatThePlaceholderGivesOrTheDefault() throws Exception {
        CanvasTextureValues values = read("texture-values: ['', _midnight]\ntexture-default: _midnight");
        assertEquals("journal_midnight/knob", values.resolve(context(null), "journal%canvas_look%/knob"));
        assertEquals("journal/knob", values.resolve(context(""), "journal%canvas_look%/knob"));
        assertEquals("journal_midnight/knob", values.resolve(context("_unknown"), "journal%canvas_look%/knob"));
        assertEquals("widgets/knob", values.resolve(context("_midnight"), "widgets/knob"));
    }

    @Test
    void wrongValuesAreRejected() {
        assertThrows(DialogException.class, () -> read("texture-default: ''"));
        assertThrows(DialogException.class, () -> read("texture-values: []"));
        assertThrows(DialogException.class, () -> read("texture-values: ['', _midnight]\ntexture-default: _neon"));
    }

    @Test
    void theValuesAreWrittenBack() throws Exception {
        YamlConfiguration section = new YamlConfiguration();
        read("texture-values: ['', _midnight]\ntexture-default: _midnight").serialize(section);
        assertEquals(List.of("", "_midnight"), section.getStringList("texture-values"));
        assertEquals("_midnight", section.getString("texture-default"));
        YamlConfiguration plain = new YamlConfiguration();
        CanvasTextureValues.NONE.serialize(plain);
        assertTrue(plain.getKeys(false).isEmpty());
    }

    @Test
    void aToggleDeclaresItsGlyphsOncePerValue() throws Exception {
        CanvasTextureValues values = read("texture-values: ['', _midnight]");
        CanvasWidgetSettings settings = new CanvasWidgetSettings("music", "music", "", CanvasStateService.Keep.OPEN, 0, 20, null, List.of(), true,
                List.of(), values);
        ToggleWidget toggle = new ToggleWidget(settings, "journal%canvas_look%/switch_on", "journal%canvas_look%/switch_off", null, "default", 28);
        GlyphCell cell = new GlyphCell(Key.key("zmenu", "font/canvas/x.png"), 1, 1, 0, 0, 10, 10, 10, 10, null, null, 0);
        List<String> declared = new ArrayList<>();
        toggle.collectVariants(new CanvasVariants() {
            @Override
            public void glyph(@NotNull ResolvedGlyph glyph, int y) {
                declared.add(glyph.reference());
            }

            @Override
            public void text(@NotNull String font, int y) {
            }

            @Override
            public void area(int y, int width, int height) {
            }

            @Override
            public @Nullable ResolvedGlyph resolve(@NotNull String reference) {
                return new ResolvedGlyph(reference, List.of(cell), false);
            }
        });
        assertEquals(List.of("journal/switch_on", "journal_midnight/switch_on", "journal/switch_off", "journal_midnight/switch_off"), declared);
    }
}
