package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads block and item models with their parents, as the client does.
 */
public final class ModelLoader {

    private static final int MAX_PARENTS = 32;
    private static final int MAX_LAYERS = 16;
    private static final String GENERATED = "builtin/generated";

    private final IconAssets assets;
    private final Map<Key, Optional<BlockModel>> cache = new ConcurrentHashMap<>();
    private final Map<Key, Optional<BlockModel>> baseCache = new ConcurrentHashMap<>();

    /**
     * @param assets Where the models are read from.
     */
    public ModelLoader(@NotNull IconAssets assets) {
        this.assets = assets;
    }

    /**
     * @param reference A model reference, such as {@code minecraft:block/stone} or {@code block/stone}.
     * @return The key it names, the {@code minecraft} namespace by default.
     */
    public static @NotNull Key key(@NotNull String reference) {
        int colon = reference.indexOf(':');
        if (colon < 0) return Key.key(Key.MINECRAFT_NAMESPACE, reference);
        return Key.key(reference.substring(0, colon), reference.substring(colon + 1));
    }

    /**
     * @param model The model, such as {@code minecraft:block/stone}.
     * @return The resolved model, or an empty result if it or a parent is missing or unreadable, or it is drawn
     * by code (a parent other than {@code builtin/generated} that is not a file).
     */
    public @NotNull Optional<BlockModel> load(@NotNull Key model) {
        return this.cache.computeIfAbsent(model, key -> this.resolve(key, false));
    }

    /**
     * Loads the {@code base} of a {@code special} model, which only gives its {@code gui} display and light: a
     * {@code minecraft:builtin/...} parent ends the chain instead of failing it, as in the client, which drops a parent
     * it does not have. ItemsAdder writes {@code item/shield} with the legacy parent {@code builtin/entity}.
     *
     * @param model The base model, such as {@code minecraft:item/shield}.
     * @return The resolved model, or an empty result if it or a parent that is not built in is missing.
     */
    public @NotNull Optional<BlockModel> loadBase(@NotNull Key model) {
        return this.baseCache.computeIfAbsent(model, key -> this.resolve(key, true));
    }

    private @NotNull Optional<BlockModel> resolve(@NotNull Key model, boolean builtinEndsChain) {
        Map<String, String> textures = new HashMap<>();
        JsonElement elements = null;
        JsonObject gui = null;
        String guiLight = null;
        boolean generated = false;
        Key current = model;
        for (int depth = 0; current != null; depth++) {
            if (depth > MAX_PARENTS) return Optional.empty();
            if (current.asString().equals(Key.MINECRAFT_NAMESPACE + ":" + GENERATED)) {
                generated = true;
                break;
            }
            if (builtinEndsChain && depth > 0 && current.namespace().equals(Key.MINECRAFT_NAMESPACE) && current.value().startsWith("builtin/")) break;
            Optional<JsonObject> file = this.assets.json("assets/" + current.namespace() + "/models/" + current.value() + ".json");
            if (file.isEmpty()) return Optional.empty();
            JsonObject json = file.get();
            try {
                if (json.has("textures") && json.get("textures").isJsonObject()) {
                    for (var entry : json.getAsJsonObject("textures").entrySet()) {
                        if (entry.getValue().isJsonPrimitive()) textures.putIfAbsent(entry.getKey(), entry.getValue().getAsString());
                        else if (entry.getValue().isJsonObject() && entry.getValue().getAsJsonObject().has("sprite")) {
                            textures.putIfAbsent(entry.getKey(), entry.getValue().getAsJsonObject().get("sprite").getAsString());
                        }
                    }
                }
                if (elements == null && json.has("elements")) elements = json.get("elements");
                if (gui == null && json.has("display") && json.getAsJsonObject("display").has("gui")) {
                    gui = json.getAsJsonObject("display").getAsJsonObject("gui");
                }
                if (guiLight == null && json.has("gui_light")) guiLight = json.get("gui_light").getAsString();
                current = json.has("parent") ? key(json.get("parent").getAsString()) : null;
            } catch (RuntimeException exception) {
                return Optional.empty();
            }
        }
        Map<String, String> resolvedTextures = new LinkedHashMap<>();
        textures.forEach((name, value) -> resolvedTextures.put(name, value.startsWith("#") ? value : key(value).asString()));
        BlockModel.Display display = gui == null ? BlockModel.Display.NONE : display(gui);
        BlockModel.GuiLight light = "front".equals(guiLight) ? BlockModel.GuiLight.FRONT : BlockModel.GuiLight.SIDE;
        try {
            if (elements != null) return Optional.of(new BlockModel(resolvedTextures, elements(elements), display, light, false));
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
        if (generated) return Optional.of(new BlockModel(resolvedTextures, layers(resolvedTextures), display, light, true));
        return Optional.of(new BlockModel(resolvedTextures, List.of(), display, light, false));
    }

    private static @NotNull BlockModel.Display display(@NotNull JsonObject gui) {
        return new BlockModel.Display(
                Transform.vector(gui.get("rotation"), 3, 0),
                Transform.vector(gui.get("translation"), 3, 0),
                Transform.vector(gui.get("scale"), 3, 1));
    }

    private static @NotNull List<BlockModel.Element> layers(@NotNull Map<String, String> textures) {
        List<BlockModel.Element> layers = new ArrayList<>();
        for (int layer = 0; layer < MAX_LAYERS && textures.containsKey("layer" + layer); layer++) {
            Map<BlockModel.Direction, BlockModel.Face> faces = new EnumMap<>(BlockModel.Direction.class);
            faces.put(BlockModel.Direction.SOUTH, new BlockModel.Face(new double[]{0, 0, 16, 16}, "#layer" + layer, 0, layer));
            double z = 8 + layer * 0.01;
            layers.add(new BlockModel.Element(new double[]{0, 0, z}, new double[]{16, 16, z}, null, false, faces));
        }
        return layers;
    }

    private static @NotNull List<BlockModel.Element> elements(@NotNull JsonElement json) {
        List<BlockModel.Element> elements = new ArrayList<>();
        for (JsonElement entry : json.getAsJsonArray()) {
            JsonObject element = entry.getAsJsonObject();
            Map<BlockModel.Direction, BlockModel.Face> faces = new EnumMap<>(BlockModel.Direction.class);
            if (element.has("faces")) {
                for (var face : element.getAsJsonObject("faces").entrySet()) {
                    BlockModel.Direction direction = BlockModel.Direction.byName(face.getKey());
                    if (direction == null) continue;
                    faces.put(direction, face(face.getValue().getAsJsonObject()));
                }
            }
            boolean shade = !element.has("shade") || element.get("shade").getAsBoolean();
            elements.add(new BlockModel.Element(
                    Transform.vector(element.get("from"), 3, 0),
                    Transform.vector(element.get("to"), 3, 16),
                    rotation(element.get("rotation")),
                    shade,
                    faces));
        }
        return List.copyOf(elements);
    }

    private static @NotNull BlockModel.Face face(@NotNull JsonObject face) {
        double[] uv = face.has("uv") ? Transform.vector(face.get("uv"), 4, 0) : null;
        int rotation = face.has("rotation") ? Math.floorMod(face.get("rotation").getAsInt(), 360) : 0;
        int tint = face.has("tintindex") ? face.get("tintindex").getAsInt() : -1;
        return new BlockModel.Face(uv, face.get("texture").getAsString(), rotation, tint);
    }

    private static @Nullable BlockModel.ElementRotation rotation(@Nullable JsonElement json) {
        if (json == null || !json.isJsonObject()) return null;
        JsonObject rotation = json.getAsJsonObject();
        double[] origin = Transform.vector(rotation.get("origin"), 3, 8);
        boolean rescale = rotation.has("rescale") && rotation.get("rescale").getAsBoolean();
        if (rotation.has("axis")) {
            String axis = rotation.get("axis").getAsString();
            return new BlockModel.ElementRotation(origin, axis.isEmpty() ? 'y' : axis.charAt(0), rotation.get("angle").getAsDouble(), rescale);
        }
        for (char axis : new char[]{'x', 'y', 'z'}) {
            String name = String.valueOf(axis);
            if (rotation.has(name) && rotation.get(name).getAsDouble() != 0) {
                return new BlockModel.ElementRotation(origin, axis, rotation.get(name).getAsDouble(), rescale);
            }
        }
        return null;
    }
}
