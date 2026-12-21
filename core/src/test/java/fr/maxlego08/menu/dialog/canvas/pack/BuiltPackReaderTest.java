package fr.maxlego08.menu.dialog.canvas.pack;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuiltPackReaderTest {

    private static final String STICK = "assets/minecraft/items/stick.json";
    private static final String MCMETA = """
            {"pack":{"pack_format":84,"min_format":32,"max_format":9999,"description":"test"},
             "overlays":{"entries":[
               {"directory":"old","formats":[42,64],"min_format":42,"max_format":64},
               {"directory":"modern","formats":[63,64],"min_format":63,"max_format":87},
               {"directory":"newest","min_format":88,"max_format":9999},
               {"directory":"also_newest","min_format":[88,0],"max_format":[9999,0]}]}}""";

    @TempDir
    Path folder;

    private @NotNull Path zip(@NotNull String name, @NotNull Map<String, String> files) throws IOException {
        Path zip = this.folder.resolve(name);
        try (OutputStream output = Files.newOutputStream(zip); ZipOutputStream stream = new ZipOutputStream(output)) {
            for (Map.Entry<String, String> file : files.entrySet()) {
                stream.putNextEntry(new ZipEntry(file.getKey()));
                stream.write(file.getValue().getBytes(StandardCharsets.UTF_8));
                stream.closeEntry();
            }
        }
        return zip;
    }

    private static @NotNull String text(@NotNull Optional<byte[]> bytes) {
        return new String(bytes.orElseThrow(), StandardCharsets.UTF_8);
    }

    private @NotNull Path pack() throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("pack.mcmeta", MCMETA);
        files.put(STICK, "base");
        files.put("old/" + STICK, "old");
        files.put("modern/" + STICK, "modern");
        files.put("newest/" + STICK, "newest");
        files.put("also_newest/assets/minecraft/items/blaze_rod.json", "also");
        files.put("assets/minecraft/models/item/stick.json", "model");
        files.put("assets/zmenu/items/real/empty.json", "own");
        files.put("assets/minecraft/sounds.json", "sounds");
        return this.zip("pack.zip", files);
    }

    @Test
    void theOverlaysOfTheVersionReplaceTheBaseLastOneWinning() throws IOException {
        Path zip = this.pack();
        assertEquals("newest", text(new BuiltPackReader(new PackFormat.Format(88, 0)).read(zip, STICK)));
        assertEquals("also", text(new BuiltPackReader(new PackFormat.Format(88, 0)).read(zip, "assets/minecraft/items/blaze_rod.json")));
        assertEquals("modern", text(new BuiltPackReader(new PackFormat.Format(75, 0)).read(zip, STICK)));
        assertEquals("modern", text(new BuiltPackReader(new PackFormat.Format(64, 0)).read(zip, STICK)));
        assertEquals("old", text(new BuiltPackReader(new PackFormat.Format(50, 0)).read(zip, STICK)));
        assertEquals("base", text(new BuiltPackReader(new PackFormat.Format(32, 0)).read(zip, STICK)));
    }

    @Test
    void oneReaderReadsTheFilesOfAnyFormat() throws IOException {
        Path zip = this.pack();
        BuiltPackReader reader = new BuiltPackReader(new PackFormat.Format(88, 0));
        assertEquals("newest", text(reader.read(zip, STICK)));
        assertEquals("old", text(reader.read(zip, STICK, new PackFormat.Format(50, 0))));
        assertEquals("modern", text(reader.read(zip, STICK, new PackFormat.Format(75, 0))));
        assertEquals("base", text(reader.read(zip, STICK, new PackFormat.Format(32, 0))));
        assertTrue(reader.read(zip, "assets/minecraft/items/blaze_rod.json", new PackFormat.Format(75, 0)).isEmpty());
    }

    @Test
    void onlyItemsModelsTexturesAndAtlasesOutsideZMenuAreKept() throws IOException {
        Path zip = this.pack();
        BuiltPackReader reader = new BuiltPackReader(new PackFormat.Format(88, 0));
        assertEquals("model", text(reader.read(zip, "assets/minecraft/models/item/stick.json")));
        assertTrue(reader.read(zip, "assets/zmenu/items/real/empty.json").isEmpty());
        assertTrue(reader.read(zip, "assets/minecraft/sounds.json").isEmpty());
        assertTrue(reader.read(zip, "newest/" + STICK).isEmpty());
        assertTrue(reader.read(zip, "assets/minecraft/../minecraft/items/stick.json").isEmpty());
        assertTrue(reader.read(null, STICK).isEmpty());
        assertTrue(reader.read(this.folder.resolve("missing.zip"), STICK).isEmpty());
    }

    @Test
    void aChangedZipIsReadAgain() throws IOException {
        Path zip = this.zip("pack.zip", Map.of(STICK, "first"));
        BuiltPackReader reader = new BuiltPackReader(new PackFormat.Format(88, 0));
        assertEquals("first", text(reader.read(zip, STICK)));
        Files.setLastModifiedTime(zip, FileTime.fromMillis(1_000));
        this.zip("pack.zip", Map.of(STICK, "second"));
        Files.setLastModifiedTime(zip, FileTime.fromMillis(2_000));
        assertEquals("second", text(reader.read(zip, STICK)));
    }

    @Test
    void theAtlasesOfTheVersionAreKept() throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("pack.mcmeta", MCMETA);
        files.put("assets/minecraft/atlases/items.json", "base");
        files.put("newest/assets/minecraft/atlases/items.json", "newest");
        Path zip = this.zip("atlas.zip", files);
        assertEquals("newest", text(new BuiltPackReader(new PackFormat.Format(88, 0)).read(zip, "assets/minecraft/atlases/items.json")));
        assertEquals("base", text(new BuiltPackReader(new PackFormat.Format(32, 0)).read(zip, "assets/minecraft/atlases/items.json")));
    }

    @Test
    void aMaxWrittenAsANumberCoversEveryMinor() {
        JsonObject overlay = JsonParser.parseString("{\"directory\":\"a\",\"min_format\":97,\"max_format\":97}").getAsJsonObject();
        assertTrue(BuiltPackReader.applies(overlay, new PackFormat.Format(97, 1)));
        JsonObject exact = JsonParser.parseString("{\"directory\":\"a\",\"min_format\":[97,2],\"max_format\":[97,5]}").getAsJsonObject();
        assertFalse(BuiltPackReader.applies(exact, new PackFormat.Format(97, 1)));
        assertTrue(BuiltPackReader.applies(exact, new PackFormat.Format(97, 3)));
        JsonObject legacy = JsonParser.parseString("{\"directory\":\"a\",\"formats\":{\"min_inclusive\":46,\"max_inclusive\":55}}").getAsJsonObject();
        assertTrue(BuiltPackReader.applies(legacy, new PackFormat.Format(55, 0)));
        assertFalse(BuiltPackReader.applies(legacy, new PackFormat.Format(63, 0)));
        assertTrue(BuiltPackReader.applies(JsonParser.parseString("{\"formats\":55}").getAsJsonObject(), new PackFormat.Format(55, 0)));
        assertFalse(BuiltPackReader.applies(JsonParser.parseString("{\"directory\":\"a\"}").getAsJsonObject(), new PackFormat.Format(55, 0)));
    }
}
