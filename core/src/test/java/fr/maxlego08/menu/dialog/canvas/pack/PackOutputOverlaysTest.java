package fr.maxlego08.menu.dialog.canvas.pack;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class PackOutputOverlaysTest {

    private static SortedMap<String, byte[]> files(String... pathAndContent) {
        SortedMap<String, byte[]> files = new TreeMap<>();
        for (int index = 0; index < pathAndContent.length; index += 2) {
            files.put(pathAndContent[index], pathAndContent[index + 1].getBytes(StandardCharsets.UTF_8));
        }
        return files;
    }

    @Test
    void overlayFilesGoUnderTheirDirectory() {
        PackFormat.Overlay overlay = new PackFormat.Overlay("zmenu_26_3", PackFormat.Range.ofVersions("26.3", "26.3"));
        Map<PackFormat.Overlay, SortedMap<String, byte[]>> overlays = new LinkedHashMap<>();
        overlays.put(overlay, files("assets/minecraft/shaders/core/gui.fsh", "b"));

        SortedMap<String, byte[]> all = PackOutput.withOverlays(files("assets/zmenu/font/a.json", "a"), overlays);
        assertEquals(List.of("assets/zmenu/font/a.json", "zmenu_26_3/assets/minecraft/shaders/core/gui.fsh"), List.copyOf(all.keySet()));
    }

    @Test
    void overlaysChangeTheContentHash() {
        SortedMap<String, byte[]> base = files("assets/zmenu/font/a.json", "a");
        Map<PackFormat.Overlay, SortedMap<String, byte[]>> overlays = new LinkedHashMap<>();
        overlays.put(new PackFormat.Overlay("zmenu_x", PackFormat.Range.ofVersions("26.3", "26.3")), files("assets/x", "x"));
        assertEquals(PackOutput.contentHash(base), PackOutput.contentHash(PackOutput.withOverlays(base, Map.of())));
        assertNotEquals(PackOutput.contentHash(base), PackOutput.contentHash(PackOutput.withOverlays(base, overlays)));
    }
}
