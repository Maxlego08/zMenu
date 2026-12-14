package fr.maxlego08.menu.dialog.canvas.pack;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.SortedMap;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PackOutputTest {

    @Test
    void zipHashIsTheHashOfTheWrittenFile(@TempDir Path folder) throws Exception {
        SortedMap<String, byte[]> files = new TreeMap<>();
        files.put("assets/zmenu/font/a.json", "{\"providers\":[]}".getBytes(StandardCharsets.UTF_8));
        files.put("pack.mcmeta", "{}".getBytes(StandardCharsets.UTF_8));
        Path zip = folder.resolve("pack.zip");

        String sha1 = PackOutput.writeZip(zip, files);

        String expected = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(zip)));
        assertEquals(expected, sha1);
        assertFalse(Files.exists(folder.resolve("pack.zip.tmp")));
    }

    @Test
    void writeFolderReplacesAFileOfTheSameSizeWithOtherBytes(@TempDir Path folder) throws Exception {
        SortedMap<String, byte[]> files = new TreeMap<>();
        files.put("a.txt", "abc".getBytes(StandardCharsets.UTF_8));
        PackOutput.writeFolder(folder, files);
        files.put("a.txt", "xyz".getBytes(StandardCharsets.UTF_8));
        files.put("b.txt", "longer".getBytes(StandardCharsets.UTF_8));

        PackOutput.writeFolder(folder, files);

        assertArrayEquals("xyz".getBytes(StandardCharsets.UTF_8), Files.readAllBytes(folder.resolve("a.txt")));
        assertArrayEquals("longer".getBytes(StandardCharsets.UTF_8), Files.readAllBytes(folder.resolve("b.txt")));
    }
}
