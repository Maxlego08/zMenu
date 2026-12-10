package fr.maxlego08.menu.dialog.canvas.pack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import fr.maxlego08.menu.api.version.MinecraftVersion;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The resource pack format of each Minecraft version able to show dialogs, and the {@code pack.mcmeta} of
 * the standalone pack, which can declare a range of formats and overlays.
 * <p>
 * From format 65 a format has a major and a minor number, and {@code pack.mcmeta} uses
 * {@code min_format}/{@code max_format}. A range reaching below 65 also needs the deprecated
 * {@code pack_format} and {@code supported_formats}, and then every overlay entry needs {@code formats}.
 */
public final class PackFormat {

    /**
     * The first format using {@code min_format} and {@code max_format}.
     */
    public static final int SPLIT_FORMAT = 65;

    private static final Map<String, Format> FORMATS = new LinkedHashMap<>();
    private static final Pattern OVERLAY_DIRECTORY = Pattern.compile("[a-z0-9_.-]+");

    static {
        FORMATS.put("1.21.6", new Format(63, 0));
        FORMATS.put("1.21.7", new Format(64, 0));
        FORMATS.put("1.21.9", new Format(69, 0));
        FORMATS.put("1.21.11", new Format(75, 0));
        FORMATS.put("26.1", new Format(84, 0));
        FORMATS.put("26.2", new Format(88, 0));
        FORMATS.put("26.3", new Format(97, 1));
        FORMATS.put("26.4", new Format(104, 0));
    }

    private PackFormat() {
    }

    /**
     * @param version A Minecraft version.
     * @return The pack format of the newest known version not newer than it.
     */
    public static @NotNull Format forVersion(@NotNull String version) {
        MinecraftVersion target = MinecraftVersion.parse(version);
        Format format = FORMATS.values().iterator().next();
        for (Map.Entry<String, Format> entry : FORMATS.entrySet()) {
            if (target.isAtLeast(MinecraftVersion.parse(entry.getKey()))) format = entry.getValue();
        }
        return format;
    }

    /**
     * @return The newest version of the table.
     */
    public static @NotNull String newestKnownVersion() {
        return List.copyOf(FORMATS.keySet()).getLast();
    }

    /**
     * @param min The oldest version, included.
     * @param max The newest version, included.
     * @return The versions of the table between them, oldest first, starting with the entry {@code min}
     * falls in.
     */
    public static @NotNull List<String> knownVersions(@NotNull String min, @NotNull String max) {
        MinecraftVersion from = MinecraftVersion.parse(min);
        MinecraftVersion to = MinecraftVersion.parse(max);
        List<String> versions = new ArrayList<>();
        String floor = null;
        for (String version : FORMATS.keySet()) {
            MinecraftVersion value = MinecraftVersion.parse(version);
            if (value.isAfter(to)) break;
            if (value.isAtMost(from)) floor = version;
            else versions.add(version);
        }
        if (floor != null) versions.addFirst(floor);
        return versions;
    }

    /**
     * @param format      The only format of the pack.
     * @param description The description shown in the client.
     * @return The content of {@code pack.mcmeta}.
     */
    public static @NotNull JsonObject mcmeta(@NotNull Format format, @NotNull String description) {
        return mcmeta(new Range(format, format), List.of(), description);
    }

    /**
     * @param range       The formats the pack supports.
     * @param overlays    The overlays, in the order the client applies them.
     * @param description The description shown in the client.
     * @return The content of {@code pack.mcmeta}.
     */
    public static @NotNull JsonObject mcmeta(@NotNull Range range, @NotNull List<Overlay> overlays, @NotNull String description) {
        JsonObject pack = new JsonObject();
        pack.addProperty("description", description);
        boolean legacy = range.reachesLegacy();
        if (legacy) {
            pack.addProperty("pack_format", range.min().major());
            pack.add("supported_formats", legacyRange(range));
        }
        if (!legacy || range.max().major() >= SPLIT_FORMAT) {
            pack.add("min_format", range.min().minJson());
            pack.add("max_format", range.max().maxJson());
        }
        JsonObject root = new JsonObject();
        root.add("pack", pack);

        if (!overlays.isEmpty()) {
            boolean legacyEntries = legacy || overlays.stream().anyMatch(overlay -> overlay.range().reachesLegacy());
            JsonArray entries = new JsonArray();
            for (Overlay overlay : overlays) {
                JsonObject entry = new JsonObject();
                entry.addProperty("directory", overlay.directory());
                if (legacyEntries) entry.add("formats", legacyRange(overlay.range()));
                entry.add("min_format", overlay.range().min().minJson());
                entry.add("max_format", overlay.range().max().maxJson());
                entries.add(entry);
            }
            JsonObject section = new JsonObject();
            section.add("entries", entries);
            root.add("overlays", section);
        }
        return root;
    }

    private static @NotNull JsonObject legacyRange(@NotNull Range range) {
        JsonObject supported = new JsonObject();
        supported.addProperty("min_inclusive", range.min().major());
        supported.addProperty("max_inclusive", range.max().major());
        return supported;
    }

    /**
     * A resource pack format.
     *
     * @param major The major number, the only one before format 65.
     * @param minor The minor number, 0 before format 65.
     */
    public record Format(int major, int minor) implements Comparable<Format> {

        public Format {
            if (major <= 0 || minor < 0) throw new IllegalArgumentException("Invalid pack format " + major + "." + minor);
        }

        @Override
        public int compareTo(@NotNull Format other) {
            return major != other.major ? Integer.compare(major, other.major) : Integer.compare(minor, other.minor);
        }

        private @NotNull JsonElement minJson() {
            if (minor == 0) return new JsonPrimitive(major);
            JsonArray array = new JsonArray();
            array.add(major);
            array.add(minor);
            return array;
        }

        private @NotNull JsonElement maxJson() {
            return this.minJson();
        }

        @Override
        public @NotNull String toString() {
            return major + "." + minor;
        }
    }

    /**
     * Formats from {@code min} to {@code max}, both included. The client reads a format written as a single
     * number as minor 0, so a minor number is always written: {@code [97, 1]}.
     *
     * @param min The oldest format.
     * @param max The newest format.
     */
    public record Range(@NotNull Format min, @NotNull Format max) {

        public Range {
            if (min.compareTo(max) > 0) throw new IllegalArgumentException("Pack format range " + min + " > " + max);
        }

        /**
         * @param minVersion The oldest Minecraft version.
         * @param maxVersion The newest Minecraft version.
         * @return The formats of those versions.
         */
        public static @NotNull Range ofVersions(@NotNull String minVersion, @NotNull String maxVersion) {
            return new Range(forVersion(minVersion), forVersion(maxVersion));
        }

        /**
         * @return True if the range includes a format older than {@value #SPLIT_FORMAT}.
         */
        public boolean reachesLegacy() {
            return min.major() < SPLIT_FORMAT;
        }
    }

    /**
     * An overlay of the pack: files of {@code directory} put over the base files by clients of
     * {@code range}.
     *
     * @param directory The folder at the root of the pack, lowercase letters, digits, {@code _ - .}.
     * @param range     The formats that apply it.
     */
    public record Overlay(@NotNull String directory, @NotNull Range range) {

        public Overlay {
            if (!OVERLAY_DIRECTORY.matcher(directory).matches()) throw new IllegalArgumentException("Invalid overlay directory " + directory);
        }
    }
}
