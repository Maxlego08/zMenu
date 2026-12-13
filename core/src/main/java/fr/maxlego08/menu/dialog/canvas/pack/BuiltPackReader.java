package fr.maxlego08.menu.dialog.canvas.pack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Reads the zip a pack plugin built (ItemsAdder, Nexo, CraftEngine), as a client of the server's version sees it:
 * the files of the overlays of its {@code pack.mcmeta} that apply to that version replace the base ones, the last
 * overlay winning. Only item definitions, models, textures and atlases are kept, outside zMenu's own namespace.
 * <p>
 * The zip is read with {@link ZipFile}, which trusts the central directory: zips protected against unzipping
 * (ItemsAdder's {@code protect-file-from-unzip}) are read too. It is read into memory and closed at once, so the
 * plugin can replace it, and read again when its modification time changes.
 */
public final class BuiltPackReader {

    private static final String MCMETA = "pack.mcmeta";
    private static final String ASSETS = "assets/";
    private static final String OWN = "assets/zmenu/";

    private final PackFormat.Format format;
    private Path path;
    private long modified;
    private Map<String, byte[]> files = Map.of();

    /**
     * @param format The pack format the files are read for.
     */
    public BuiltPackReader(@NotNull PackFormat.Format format) {
        this.format = format;
    }

    /**
     * @return A reader for the server's version.
     */
    public static @NotNull BuiltPackReader forServer() {
        return new BuiltPackReader(PackFormat.forVersion(Bukkit.getMinecraftVersion()));
    }

    /**
     * Reads a file of the pack.
     *
     * @param zip  The zip the plugin built, or null when unknown.
     * @param path The path inside the pack, such as {@code assets/minecraft/items/stick.json}.
     * @return The bytes the client of the server's version gets, or an empty result.
     */
    public synchronized @NotNull Optional<byte[]> read(@Nullable Path zip, @NotNull String path) {
        if (zip == null || path.contains("..")) return Optional.empty();
        try {
            if (!Files.isRegularFile(zip)) return Optional.empty();
            long time = Files.getLastModifiedTime(zip).toMillis();
            if (!zip.equals(this.path) || time != this.modified) {
                this.files = this.load(zip);
                this.path = zip;
                this.modified = time;
            }
        } catch (IOException | RuntimeException exception) {
            return Optional.empty();
        }
        return Optional.ofNullable(this.files.get(path));
    }

    private @NotNull Map<String, byte[]> load(@NotNull Path zip) throws IOException {
        Map<String, byte[]> files = new HashMap<>();
        try (ZipFile file = new ZipFile(zip.toFile())) {
            List<String> overlays = this.overlays(file);
            Map<String, Integer> rank = new HashMap<>();
            for (int index = 0; index < overlays.size(); index++) rank.put(overlays.get(index) + "/", index + 1);
            Map<String, Integer> chosen = new HashMap<>();
            Enumeration<? extends ZipEntry> entries = file.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) continue;
                String name = entry.getName();
                int level = 0;
                if (!name.startsWith(ASSETS)) {
                    int slash = name.indexOf('/');
                    if (slash < 0) continue;
                    Integer overlay = rank.get(name.substring(0, slash + 1));
                    if (overlay == null) continue;
                    level = overlay;
                    name = name.substring(slash + 1);
                }
                if (!kept(name)) continue;
                Integer previous = chosen.get(name);
                if (previous != null && previous > level) continue;
                try (InputStream input = file.getInputStream(entry)) {
                    files.put(name, input.readAllBytes());
                }
                chosen.put(name, level);
            }
        }
        return files;
    }

    private static boolean kept(@NotNull String name) {
        if (!name.startsWith(ASSETS) || name.startsWith(OWN)) return false;
        return name.contains("/items/") || name.contains("/models/") || name.contains("/textures/") || name.contains("/atlases/");
    }

    /**
     * @return The directories of the overlays that apply to the format, in the order the client applies them.
     */
    private @NotNull List<String> overlays(@NotNull ZipFile file) throws IOException {
        ZipEntry entry = file.getEntry(MCMETA);
        if (entry == null) return List.of();
        JsonObject root;
        try (InputStream input = file.getInputStream(entry)) {
            JsonElement parsed = JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) return List.of();
            root = parsed.getAsJsonObject();
        } catch (RuntimeException exception) {
            return List.of();
        }
        if (!root.has("overlays") || !root.get("overlays").isJsonObject()) return List.of();
        JsonElement entries = root.getAsJsonObject("overlays").get("entries");
        if (entries == null || !entries.isJsonArray()) return List.of();
        List<String> directories = new ArrayList<>();
        for (JsonElement element : entries.getAsJsonArray()) {
            if (!element.isJsonObject()) continue;
            JsonObject overlay = element.getAsJsonObject();
            if (!overlay.has("directory") || !applies(overlay, this.format)) continue;
            directories.add(overlay.get("directory").getAsString());
        }
        return directories;
    }

    /**
     * @param overlay An entry of {@code overlays.entries}.
     * @param format  A pack format.
     * @return Whether a client of that format applies the overlay: by {@code min_format} and {@code max_format}
     * when the entry has them, else by {@code formats}.
     */
    static boolean applies(@NotNull JsonObject overlay, @NotNull PackFormat.Format format) {
        try {
            if (overlay.has("min_format") || overlay.has("max_format")) {
                PackFormat.Format min = overlay.has("min_format") ? bound(overlay.get("min_format"), false) : null;
                PackFormat.Format max = overlay.has("max_format") ? bound(overlay.get("max_format"), true) : null;
                return (min == null || format.compareTo(min) >= 0) && (max == null || format.compareTo(max) <= 0);
            }
            JsonElement formats = overlay.get("formats");
            if (formats == null) return false;
            int min;
            int max;
            if (formats.isJsonPrimitive()) {
                min = max = formats.getAsInt();
            } else if (formats.isJsonArray()) {
                JsonArray array = formats.getAsJsonArray();
                min = array.get(0).getAsInt();
                max = array.get(array.size() - 1).getAsInt();
            } else {
                JsonObject range = formats.getAsJsonObject();
                min = range.get("min_inclusive").getAsInt();
                max = range.get("max_inclusive").getAsInt();
            }
            return format.major() >= min && format.major() <= max;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    /**
     * A bound written as a number (every minor of that major) or as {@code [major, minor]}.
     */
    private static @NotNull PackFormat.Format bound(@NotNull JsonElement element, boolean max) {
        if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            return new PackFormat.Format(array.get(0).getAsInt(), array.size() > 1 ? array.get(1).getAsInt() : 0);
        }
        return new PackFormat.Format(element.getAsInt(), max ? Integer.MAX_VALUE : 0);
    }
}
