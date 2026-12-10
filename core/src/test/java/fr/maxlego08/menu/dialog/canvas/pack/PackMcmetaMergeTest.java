package fr.maxlego08.menu.dialog.canvas.pack;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PackMcmetaMergeTest {

    private static final String ZMENU = PackFormat.mcmeta(PackFormat.Range.ofVersions("26.2", "26.4"),
            List.of(new PackFormat.Overlay("zmenu_gui_97", PackFormat.Range.ofVersions("26.3", "26.3"))), "z").toString();

    private static JsonObject merge(String host) {
        return JsonParser.parseString(PackMcmetaMerge.addOverlays(host, ZMENU).orElseThrow()).getAsJsonObject();
    }

    @Test
    void entriesAreAddedAfterTheHostOnes() {
        JsonObject merged = merge("{\"pack\":{\"description\":\"h\",\"min_format\":88,\"max_format\":104},"
                + "\"overlays\":{\"entries\":[{\"directory\":\"host\",\"min_format\":97,\"max_format\":104}]}}");
        assertEquals("h", merged.getAsJsonObject("pack").get("description").getAsString());
        assertEquals(JsonParser.parseString("[{\"directory\":\"host\",\"min_format\":97,\"max_format\":104},"
                + "{\"directory\":\"zmenu_gui_97\",\"min_format\":[97,1],\"max_format\":[97,1]}]"), merged.getAsJsonObject("overlays").get("entries"));
    }

    @Test
    void aLegacyHostGetsFormatsOnZmenuEntries() {
        JsonObject merged = merge("{\"pack\":{\"description\":\"h\",\"pack_format\":63,\"supported_formats\":[63,104],\"min_format\":63,\"max_format\":104}}");
        JsonObject entry = merged.getAsJsonObject("overlays").getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals(JsonParser.parseString("{\"min_inclusive\":97,\"max_inclusive\":97}"), entry.get("formats"));
    }

    @Test
    void anEntryWithTheSameDirectoryIsReplaced() {
        JsonObject merged = merge("{\"pack\":{\"min_format\":88,\"max_format\":104},\"overlays\":{\"entries\":[{\"directory\":\"zmenu_gui_97\",\"min_format\":1,\"max_format\":1}]}}");
        assertEquals(1, merged.getAsJsonObject("overlays").getAsJsonArray("entries").size());
        assertEquals(JsonParser.parseString("[97,1]"), merged.getAsJsonObject("overlays").getAsJsonArray("entries").get(0).getAsJsonObject().get("max_format"));
    }

    @Test
    void unreadableFilesGiveNothing() {
        assertTrue(PackMcmetaMerge.addOverlays("not json", ZMENU).isEmpty());
        String host = "{\"pack\":{\"min_format\":88,\"max_format\":88}}";
        assertEquals(host, PackMcmetaMerge.addOverlays(host, "{\"pack\":{}}").orElseThrow());
    }
}
