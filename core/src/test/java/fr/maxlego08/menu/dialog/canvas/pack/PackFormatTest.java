package fr.maxlego08.menu.dialog.canvas.pack;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PackFormatTest {

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    @Test
    void formatOfVersions() {
        assertEquals(new PackFormat.Format(63, 0), PackFormat.forVersion("1.21.6"));
        assertEquals(new PackFormat.Format(64, 0), PackFormat.forVersion("1.21.8"));
        assertEquals(new PackFormat.Format(88, 0), PackFormat.forVersion("26.2"));
        assertEquals(new PackFormat.Format(97, 1), PackFormat.forVersion("26.3"));
        assertEquals(new PackFormat.Format(104, 0), PackFormat.forVersion("26.4"));
        assertEquals(new PackFormat.Format(104, 0), PackFormat.forVersion("26.9"));
        assertEquals("26.4", PackFormat.newestKnownVersion());
    }

    @Test
    void knownVersionsStartWithTheEntryOfMin() {
        assertEquals(List.of("1.21.7", "1.21.9", "1.21.11"), PackFormat.knownVersions("1.21.8", "1.21.11"));
        assertEquals(List.of("26.2", "26.3", "26.4"), PackFormat.knownVersions("26.2", "26.4"));
        assertEquals(List.of("26.2"), PackFormat.knownVersions("26.2", "26.2"));
    }

    @Test
    void singleFormatAfterSplit() {
        JsonObject pack = PackFormat.mcmeta(new PackFormat.Format(88, 0), "d").getAsJsonObject("pack");
        assertEquals(json("{\"description\":\"d\",\"min_format\":88,\"max_format\":88}"), pack);
    }

    @Test
    void minorFormatIsWrittenAsArray() {
        JsonObject pack = PackFormat.mcmeta(new PackFormat.Format(97, 1), "d").getAsJsonObject("pack");
        assertEquals(json("{\"description\":\"d\",\"min_format\":[97,1],\"max_format\":[97,1]}"), pack);
    }

    @Test
    void singleLegacyFormat() {
        JsonObject pack = PackFormat.mcmeta(new PackFormat.Format(63, 0), "d").getAsJsonObject("pack");
        assertEquals(json("{\"description\":\"d\",\"pack_format\":63,\"supported_formats\":{\"min_inclusive\":63,\"max_inclusive\":63}}"), pack);
    }

    @Test
    void rangeAcrossSplitHasBothKeysAndOverlayFormats() {
        PackFormat.Range range = PackFormat.Range.ofVersions("1.21.6", "26.4");
        PackFormat.Overlay overlay = new PackFormat.Overlay("zmenu_26_3", PackFormat.Range.ofVersions("26.3", "26.3"));
        JsonObject root = PackFormat.mcmeta(range, List.of(overlay), "d");
        assertEquals(json("{\"description\":\"d\",\"pack_format\":63,\"supported_formats\":{\"min_inclusive\":63,\"max_inclusive\":104},"
                + "\"min_format\":63,\"max_format\":104}"), root.getAsJsonObject("pack"));
        assertEquals(json("{\"entries\":[{\"directory\":\"zmenu_26_3\",\"formats\":{\"min_inclusive\":97,\"max_inclusive\":97},"
                + "\"min_format\":[97,1],\"max_format\":[97,1]}]}"), root.getAsJsonObject("overlays"));
    }

    @Test
    void overlaysAfterSplitHaveNoFormats() {
        PackFormat.Range range = PackFormat.Range.ofVersions("26.1", "26.4");
        List<PackFormat.Overlay> overlays = List.of(
                new PackFormat.Overlay("zmenu_a", PackFormat.Range.ofVersions("26.1", "26.2")),
                new PackFormat.Overlay("zmenu_b", PackFormat.Range.ofVersions("26.4", "26.4")));
        JsonObject root = PackFormat.mcmeta(range, overlays, "d");
        assertFalse(root.getAsJsonObject("pack").has("pack_format"));
        assertEquals(json("{\"entries\":[{\"directory\":\"zmenu_a\",\"min_format\":84,\"max_format\":88},"
                + "{\"directory\":\"zmenu_b\",\"min_format\":104,\"max_format\":104}]}"), root.getAsJsonObject("overlays"));
    }

    @Test
    void invalidValuesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new PackFormat.Overlay("Zmenu", PackFormat.Range.ofVersions("26.3", "26.3")));
        assertThrows(IllegalArgumentException.class, () -> PackFormat.Range.ofVersions("26.4", "26.2"));
        assertTrue(PackFormat.Range.ofVersions("1.21.7", "26.2").reachesLegacy());
    }
}
