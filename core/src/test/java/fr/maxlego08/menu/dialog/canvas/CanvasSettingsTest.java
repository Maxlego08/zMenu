package fr.maxlego08.menu.dialog.canvas;

import fr.maxlego08.menu.common.canvas.TextureMetrics;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

public class CanvasSettingsTest {

    private static CanvasSettings.RequirePack requirePack(String yaml) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(yaml);
        return CanvasSettings.read(configuration).requirePack();
    }

    private static CanvasSettings settings(String yaml) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(yaml);
        return CanvasSettings.read(configuration);
    }

    @Test
    public void vanillaTexturesIsAutoByDefault() throws Exception {
        assertEquals(CanvasSettings.VanillaTextures.AUTO, settings("").vanillaTextures());
        assertEquals(CanvasSettings.VanillaTextures.AUTO, settings("dialog-canvas:\n  resource-pack:\n    vanilla-textures: maybe\n").vanillaTextures());
        assertEquals(CanvasSettings.VanillaTextures.REFERENCE, settings("dialog-canvas:\n  resource-pack:\n    vanilla-textures: Reference\n").vanillaTextures());
    }

    @Test
    public void texturePathsReplaceReferencesExceptInCopyMode() throws Exception {
        String paths = "    texture-paths:\n      \"minecraft:item/light\": \"zmenu:canvas/light\"\n      \"item/old\": \"minecraft:item/new\"\n";
        CanvasSettings auto = settings("dialog-canvas:\n  resource-pack:\n" + paths);
        assertEquals("zmenu:canvas/light", auto.texturePath("minecraft:item/light"));
        assertEquals("minecraft:item/new", auto.texturePath("minecraft:item/old"));
        assertEquals("minecraft:item/diamond", auto.texturePath("minecraft:item/diamond"));

        CanvasSettings copy = settings("dialog-canvas:\n  resource-pack:\n    vanilla-textures: copy\n" + paths);
        assertEquals("minecraft:item/light", copy.texturePath("minecraft:item/light"));
    }

    private static int widthMarkerAlpha(String value) throws Exception {
        return settings("dialog-canvas:\n  resource-pack:\n    width-marker-alpha: " + value + "\n").widthMarkerAlpha();
    }

    @Test
    public void widthMarkerAlphaIsReadWhenTheClientMeasuresItWithoutDrawingIt() throws Exception {
        assertEquals(16, settings("").widthMarkerAlpha());
        assertEquals(1, widthMarkerAlpha("1"));
        assertEquals(20, widthMarkerAlpha("20"));
        assertEquals(25, widthMarkerAlpha("25"));
    }

    @Test
    public void widthMarkerAlphaOutOfRangeIsTheDefault() throws Exception {
        assertEquals(16, widthMarkerAlpha("0"));
        assertEquals(16, widthMarkerAlpha("26"));
        assertEquals(16, widthMarkerAlpha("-1"));
        assertEquals(16, widthMarkerAlpha("many"));
    }

    @Test
    public void theShippedConfigHasTheDefaultWidthMarkerAlpha() throws Exception {
        try (InputStream stream = CanvasSettingsTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(stream, "config.yml is not on the test classpath");
            YamlConfiguration configuration = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
            assertTrue(configuration.isInt("dialog-canvas.resource-pack.width-marker-alpha"));
            assertEquals(TextureMetrics.DEFAULT_MARKER_ALPHA, CanvasSettings.read(configuration).widthMarkerAlpha());
        }
    }

    @Test
    public void requirePackIsAutoByDefault() throws Exception {
        assertEquals(CanvasSettings.RequirePack.AUTO, requirePack(""));
        assertEquals(CanvasSettings.RequirePack.AUTO, requirePack("dialog-canvas:\n  require-pack: maybe\n"));
    }

    @Test
    public void autoTrustsPackPluginsUnlessAFailureWasReported() {
        CanvasSettings.RequirePack auto = CanvasSettings.RequirePack.AUTO;
        assertTrue(auto.showsCanvas(null, false));
        assertTrue(auto.showsCanvas(true, false));
        assertFalse(auto.showsCanvas(false, false));
        assertFalse(auto.showsCanvas(null, true));
        assertTrue(auto.showsCanvas(true, true));
        assertFalse(auto.showsCanvas(false, true));
    }

    @Test
    public void trueNeedsALoadedPackAndFalseNeverFallsBack() {
        assertFalse(CanvasSettings.RequirePack.TRUE.showsCanvas(null, false));
        assertTrue(CanvasSettings.RequirePack.TRUE.showsCanvas(true, false));
        assertTrue(CanvasSettings.RequirePack.FALSE.showsCanvas(false, true));
    }

    @Test
    public void requirePackReadsBooleansAndNames() throws Exception {
        assertEquals(CanvasSettings.RequirePack.TRUE, requirePack("dialog-canvas:\n  require-pack: true\n"));
        assertEquals(CanvasSettings.RequirePack.FALSE, requirePack("dialog-canvas:\n  require-pack: false\n"));
        assertEquals(CanvasSettings.RequirePack.AUTO, requirePack("dialog-canvas:\n  require-pack: Auto\n"));
    }
}
