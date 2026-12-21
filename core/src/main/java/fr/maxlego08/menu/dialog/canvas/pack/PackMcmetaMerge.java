package fr.maxlego08.menu.dialog.canvas.pack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Adds the overlay entries of zMenu's {@code pack.mcmeta} to the {@code pack.mcmeta} of another plugin's pack.
 * <p>
 * The other pack decides whether its entries need the deprecated {@code formats} (when it supports a format
 * older than {@value PackFormat#SPLIT_FORMAT}): zMenu's entries get or lose it to match.
 */
public final class PackMcmetaMerge {

    private PackMcmetaMerge() {
    }

    /**
     * @param host   The {@code pack.mcmeta} of the other pack.
     * @param zmenu  zMenu's {@code pack.mcmeta}.
     * @return The other {@code pack.mcmeta} with zMenu's overlay entries added after its own, replacing any
     * entry with the same directory; an empty result when either file cannot be read.
     */
    public static @NotNull Optional<String> addOverlays(@NotNull String host, @NotNull String zmenu) {
        JsonObject hostJson;
        JsonObject zmenuJson;
        try {
            hostJson = JsonParser.parseString(host).getAsJsonObject();
            zmenuJson = JsonParser.parseString(zmenu).getAsJsonObject();
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
        JsonArray ours = entries(zmenuJson);
        if (ours.isEmpty()) return Optional.of(host);

        JsonObject overlays = hostJson.has("overlays") && hostJson.get("overlays").isJsonObject() ? hostJson.getAsJsonObject("overlays") : new JsonObject();
        JsonArray theirs = entries(hostJson);
        boolean legacy = reachesLegacy(hostJson, theirs);

        Set<String> directories = new HashSet<>();
        for (JsonElement element : ours) directories.add(element.getAsJsonObject().get("directory").getAsString());
        JsonArray merged = new JsonArray();
        for (JsonElement element : theirs) {
            if (element.isJsonObject() && element.getAsJsonObject().has("directory")
                    && directories.contains(element.getAsJsonObject().get("directory").getAsString())) continue;
            merged.add(element);
        }
        for (JsonElement element : ours) {
            JsonObject entry = element.getAsJsonObject().deepCopy();
            if (legacy && !entry.has("formats")) {
                JsonObject formats = new JsonObject();
                formats.addProperty("min_inclusive", major(entry.get("min_format")));
                formats.addProperty("max_inclusive", major(entry.get("max_format")));
                entry.add("formats", formats);
            } else if (!legacy) {
                entry.remove("formats");
            }
            merged.add(entry);
        }
        overlays.add("entries", merged);
        hostJson.add("overlays", overlays);
        return Optional.of(hostJson.toString());
    }

    private static @NotNull JsonArray entries(@NotNull JsonObject mcmeta) {
        if (!mcmeta.has("overlays") || !mcmeta.get("overlays").isJsonObject()) return new JsonArray();
        JsonObject overlays = mcmeta.getAsJsonObject("overlays");
        return overlays.has("entries") && overlays.get("entries").isJsonArray() ? overlays.getAsJsonArray("entries") : new JsonArray();
    }

    private static boolean reachesLegacy(@NotNull JsonObject mcmeta, @NotNull JsonArray entries) {
        for (JsonElement element : entries) {
            if (element.isJsonObject() && element.getAsJsonObject().has("formats")) return true;
        }
        if (!mcmeta.has("pack") || !mcmeta.get("pack").isJsonObject()) return false;
        JsonObject pack = mcmeta.getAsJsonObject("pack");
        if (pack.has("supported_formats")) return true;
        if (pack.has("min_format")) return major(pack.get("min_format")) < PackFormat.SPLIT_FORMAT;
        return pack.has("pack_format") && major(pack.get("pack_format")) < PackFormat.SPLIT_FORMAT;
    }

    private static int major(@NotNull JsonElement format) {
        return format.isJsonArray() ? format.getAsJsonArray().get(0).getAsInt() : format.getAsInt();
    }
}
