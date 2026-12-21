package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.maxlego08.menu.api.dialog.canvas.RealItemElement;
import fr.maxlego08.menu.api.dialog.canvas.RealItemPose;
import fr.maxlego08.menu.common.canvas.TextureMetrics;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Writes the resource pack files that let the client draw a real item away from the slot of its dialog item body.
 * <p>
 * The client draws an item outside its 16 px slot only when its item definition sets {@code oversized_in_gui}
 * and its GUI bounding box is wider or taller than 16 px. For an item and an offset, this writes the item
 * definition {@code zmenu:real/<namespace>/<item>/x<dx>_y<dy>}: a copy of the item's own definition where every
 * model and special model gets a {@code transformation} that moves it by the offset on screen, in a composite
 * with the anchor model, with {@code oversized_in_gui}. The anchor model, written once, has two invisible
 * elements at opposite corners, which make every bounding box larger than 16 px. Their faces set their {@code uv}:
 * without it the client takes it from the element's position, outside the texture, and fails to bake the item
 * (26.2: "Cannot compute translucency out of bounds").
 * <p>
 * A {@code transformation} is applied after the model's {@code gui} display, in its rotated and scaled space, so
 * the offset is turned back by that display. Unlike the display translation (clamped to ±80), it is not clamped.
 * One GUI pixel is 1/16 block, +y is up.
 */
public final class RealItemModels {

    /**
     * The anchor model, shared by every real item.
     */
    public static final Key ANCHOR_MODEL = Key.key("zmenu", "item/real/anchor");
    /**
     * The fully transparent texture of the anchor model.
     */
    public static final Key EMPTY_TEXTURE = Key.key("zmenu", "item/real/empty");
    private static final int MAX_DEPTH = 32;
    private static final String FRONT_LIT_PREFIX = "real/lit/";

    private final IconAssets assets;
    private final Map<String, Optional<JsonObject>> files = new HashMap<>();

    /**
     * @param assets Where the item definitions and models are read from.
     */
    public RealItemModels(@NotNull IconAssets assets) {
        this.assets = assets;
    }

    /**
     * @param item The item model, such as {@code minecraft:stone}.
     * @param dx   The offset to the right, in GUI pixels.
     * @param dy   The offset upwards, in GUI pixels.
     * @return The item model of the real item drawn at this offset.
     */
    public static @NotNull Key itemModel(@NotNull Key item, int dx, int dy) {
        return itemModel(item, dx, dy, RealItemPose.DEFAULT);
    }

    /**
     * @param item The item model, such as {@code minecraft:player_head}.
     * @param dx   The offset of its centre to the right, in GUI pixels.
     * @param dy   The offset of its centre upwards, in GUI pixels.
     * @param pose Its size and rotation.
     * @return The item model of the real item drawn at this offset with this pose.
     */
    public static @NotNull Key itemModel(@NotNull Key item, int dx, int dy, @NotNull RealItemPose pose) {
        return Key.key("zmenu", "real/" + item.namespace() + "/" + item.value() + "/" + offset(dx, dy) + pose.suffix());
    }

    private static @NotNull String offset(int dx, int dy) {
        return "x" + dx + "_y" + dy;
    }

    /**
     * Writes the files of the requested real items.
     *
     * @param requests The items and their offsets.
     * @return The files, and the items that could not be written with the reason.
     */
    public @NotNull Result write(@NotNull Collection<RealItem> requests) {
        SortedMap<String, byte[]> files = new TreeMap<>();
        Map<RealItem, String> failures = new LinkedHashMap<>();
        for (RealItem request : requests) {
            Map<String, byte[]> written = new TreeMap<>();
            Optional<String> failure = this.write(request, written);
            if (failure.isPresent()) failures.put(request, failure.get());
            else files.putAll(written);
        }
        if (!files.isEmpty()) {
            files.put(modelPath(ANCHOR_MODEL), json(anchor()));
            files.put("assets/" + EMPTY_TEXTURE.namespace() + "/textures/" + EMPTY_TEXTURE.value() + ".png",
                    TextureMetrics.png(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB)));
            Key emptyItem = RealItemElement.EMPTY_ITEM_MODEL;
            files.put("assets/" + emptyItem.namespace() + "/items/" + emptyItem.value() + ".json", emptyDefinition());
        }
        return new Result(files, failures);
    }

    private @NotNull Optional<String> write(@NotNull RealItem request, @NotNull Map<String, byte[]> files) {
        Key item = request.item();
        Optional<JsonObject> definition = this.json("assets/" + item.namespace() + "/items/" + item.value() + ".json");
        if (definition.isEmpty() || !definition.get().has("model")) return Optional.of("no item definition for " + item.asString());
        JsonElement model;
        try {
            model = this.rewrite(definition.get().get("model"), Transform.IDENTITY, request, 0, files);
        } catch (MissingModel exception) {
            return Optional.of("model " + exception.getMessage() + " not found");
        }
        JsonObject anchor = new JsonObject();
        anchor.addProperty("type", "minecraft:model");
        anchor.addProperty("model", ANCHOR_MODEL.asString());
        JsonArray models = new JsonArray();
        models.add(model);
        models.add(anchor);
        JsonObject composite = new JsonObject();
        composite.addProperty("type", "minecraft:composite");
        composite.add("models", models);
        JsonObject output = definition.get().deepCopy();
        output.add("model", composite);
        output.addProperty("oversized_in_gui", true);
        files.put(definitionPath(request), json(output));
        return Optional.empty();
    }

    /**
     * @param request A real item.
     * @return The path of its item definition. A turned item also gets the models lit from the front it points at
     * ({@link #isFrontLitModel}).
     */
    public static @NotNull String definitionPath(@NotNull RealItem request) {
        Key key = itemModel(request.item(), request.dx(), request.dy(), request.pose());
        return "assets/" + key.namespace() + "/items/" + key.value() + ".json";
    }

    /**
     * @return The item definition of a real item that a version cannot draw: it draws nothing.
     */
    public static byte @NotNull [] emptyDefinition() {
        JsonObject empty = new JsonObject();
        empty.addProperty("type", "minecraft:empty");
        JsonObject definition = new JsonObject();
        definition.add("model", empty);
        return json(definition);
    }

    private @NotNull JsonElement rewrite(@NotNull JsonElement json, @NotNull Transform ancestors, @NotNull RealItem request, int depth,
                                         @NotNull Map<String, byte[]> files) {
        if (depth > MAX_DEPTH) return json.deepCopy();
        if (json.isJsonArray()) {
            JsonArray array = new JsonArray();
            for (JsonElement element : json.getAsJsonArray()) array.add(this.rewrite(element, ancestors, request, depth + 1, files));
            return array;
        }
        if (!json.isJsonObject()) return json.deepCopy();
        JsonObject source = json.getAsJsonObject();
        boolean node = source.has("type") && source.get("type").isJsonPrimitive();
        Transform own = node ? Transform.read(source.get("transformation")) : Transform.IDENTITY;
        Transform inner = ancestors.then(own);
        JsonObject object = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            object.add(entry.getKey(), this.rewrite(entry.getValue(), inner, request, depth + 1, files));
        }
        String type = node ? ModelLoader.key(object.get("type").getAsString()).value() : "";
        String model = type.equals("model") && isString(object.get("model")) ? object.get("model").getAsString()
                : type.equals("special") && isString(object.get("base")) ? object.get("base").getAsString() : null;
        if (model != null) {
            Key key = ModelLoader.key(model);
            this.move(object, key, ancestors, own, request);
            if (request.pose().rotation() != null) object.addProperty(type.equals("model") ? "model" : "base", frontLit(key, files).asString());
        }
        return object;
    }

    /**
     * Writes a model that draws another one lit from the front ({@code gui_light: front}), as flat items are: a
     * model seen from another angle than its own keeps the light of its usual view, which leaves a face seen face on
     * in the shade.
     *
     * @return The key of the model.
     */
    private static @NotNull Key frontLit(@NotNull Key model, @NotNull Map<String, byte[]> files) {
        Key lit = Key.key("zmenu", FRONT_LIT_PREFIX + model.namespace() + "/" + model.value());
        JsonObject json = new JsonObject();
        json.addProperty("parent", model.asString());
        json.addProperty("gui_light", "front");
        files.put(modelPath(lit), json(json));
        return lit;
    }

    /**
     * @param path The path of a file of the pack.
     * @return True if it is a model drawing another one lit from the front, written for a turned real item.
     */
    public static boolean isFrontLitModel(@NotNull String path) {
        return path.startsWith("assets/zmenu/models/" + FRONT_LIT_PREFIX);
    }

    private static boolean isString(@Nullable JsonElement json) {
        return json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isString();
    }

    /**
     * Sets the {@code transformation} of a model node so that it is drawn moved by the offset on screen.
     *
     * @param node      The node, a copy.
     * @param model     The model whose {@code gui} display draws the node.
     * @param ancestors The transformations of the nodes around it.
     * @param own       Its own transformation.
     * @param request   The offset.
     */
    private void move(@NotNull JsonObject node, @NotNull Key model, @NotNull Transform ancestors, @NotNull Transform own, @NotNull RealItem request) {
        JsonObject gui = this.gui(model).orElseGet(JsonObject::new);
        double[] rotation = Transform.vector(gui.get("rotation"), 3, 0);
        double[] scale = Transform.vector(gui.get("scale"), 3, 1);
        Transform display = Transform.rotation('x', rotation[0])
                .then(Transform.rotation('y', rotation[1]))
                .then(Transform.rotation('z', rotation[2]))
                .then(Transform.scale(scale[0], scale[1], scale[2]));
        if (!request.pose().isDefault()) {
            node.add("transformation", ancestors.inverse().then(posed(display, scale, request)).then(ancestors).then(own).toJson());
            return;
        }
        double[] offset = display.inverse().point(request.dx() / 16.0, request.dy() / 16.0, 0);
        Transform translation = Transform.translation(offset[0], offset[1], offset[2]);
        JsonElement existing = node.get("transformation");
        if (!ancestors.isIdentity() || (existing != null && !existing.isJsonObject())) {
            node.add("transformation", ancestors.inverse().then(translation).then(ancestors).then(own).toJson());
            return;
        }
        JsonObject transformation = existing != null ? existing.getAsJsonObject().deepCopy() : new JsonObject();
        double[] current = Transform.vector(transformation.get("translation"), 3, 0);
        JsonArray moved = new JsonArray();
        for (int axis = 0; axis < 3; axis++) moved.add(current[axis] + offset[axis]);
        transformation.add("translation", moved);
        if (!transformation.has("left_rotation")) transformation.add("left_rotation", identityRotation());
        if (!transformation.has("scale")) transformation.add("scale", ones());
        if (!transformation.has("right_rotation")) transformation.add("right_rotation", identityRotation());
        node.add("transformation", transformation);
    }

    /**
     * Gives the transformation that undoes the model's {@code gui} display, then draws it with the rotation asked
     * (the display's own otherwise) and its display scale, scaled around its centre and moved by the offset. The
     * client applies the transformation of an item model to the model's 0 to 1 cube, before moving its centre to the
     * origin for the display: the result is moved to that cube's centre and back.
     */
    private static @NotNull Transform posed(@NotNull Transform display, double @NotNull [] scale, @NotNull RealItem request) {
        RealItemPose pose = request.pose();
        Transform drawn = display;
        if (pose.rotation() != null) {
            List<Integer> rotation = pose.rotation();
            drawn = Transform.rotation('x', rotation.get(0))
                    .then(Transform.rotation('y', rotation.get(1)))
                    .then(Transform.rotation('z', rotation.get(2)))
                    .then(Transform.scale(scale[0], scale[1], scale[2]));
        }
        double size = pose.size() / 16.0;
        Transform screen = Transform.translation(request.dx() / 16.0, request.dy() / 16.0, 0).then(Transform.scale(size, size, size));
        Transform centre = Transform.translation(0.5, 0.5, 0.5);
        return centre.then(display.inverse()).then(screen).then(drawn).then(centre.inverse());
    }

    private static @NotNull JsonArray identityRotation() {
        JsonArray rotation = new JsonArray();
        rotation.add(0);
        rotation.add(0);
        rotation.add(0);
        rotation.add(1);
        return rotation;
    }

    private static @NotNull JsonArray ones() {
        JsonArray scale = new JsonArray();
        scale.add(1);
        scale.add(1);
        scale.add(1);
        return scale;
    }

    /**
     * @param model A model.
     * @return The {@code gui} display it uses, from itself or its closest parent that has one, or an empty result
     * if none has one.
     * @throws MissingModel If the model or one of its parents cannot be read.
     */
    private @NotNull Optional<JsonObject> gui(@NotNull Key model) {
        Key current = model;
        for (int depth = 0; depth < MAX_DEPTH; depth++) {
            if (current.namespace().equals(Key.MINECRAFT_NAMESPACE) && current.value().startsWith("builtin/")) return Optional.empty();
            Optional<JsonObject> json = this.json(modelPath(current));
            if (json.isEmpty()) throw new MissingModel(current.asString());
            JsonObject object = json.get();
            if (object.has("display") && object.get("display").isJsonObject()) {
                JsonElement gui = object.getAsJsonObject("display").get("gui");
                if (gui != null && gui.isJsonObject()) return Optional.of(gui.getAsJsonObject());
            }
            if (!isString(object.get("parent"))) return Optional.empty();
            current = ModelLoader.key(object.get("parent").getAsString());
        }
        return Optional.empty();
    }

    /**
     * Reads a JSON file once for this writer: the items of a pack share most of their parent models
     * ({@code item/generated}, {@code block/block}...). The files are only read, never changed.
     *
     * @param path The path inside the pack.
     * @return The file, or an empty result if it is not there.
     */
    private @NotNull Optional<JsonObject> json(@NotNull String path) {
        return this.files.computeIfAbsent(path, this.assets::json);
    }

    private static @NotNull String modelPath(@NotNull Key model) {
        return "assets/" + model.namespace() + "/models/" + model.value() + ".json";
    }

    private static @NotNull JsonObject anchor() {
        JsonObject textures = new JsonObject();
        textures.addProperty("empty", EMPTY_TEXTURE.asString());
        textures.addProperty("particle", EMPTY_TEXTURE.asString());
        JsonArray elements = new JsonArray();
        elements.add(anchorElement(-16, -15.9));
        elements.add(anchorElement(31.9, 32));
        JsonObject anchor = new JsonObject();
        anchor.add("textures", textures);
        anchor.add("elements", elements);
        return anchor;
    }

    private static @NotNull JsonObject anchorElement(double from, double to) {
        JsonArray fromArray = new JsonArray();
        fromArray.add(from);
        fromArray.add(from);
        fromArray.add(8);
        JsonArray toArray = new JsonArray();
        toArray.add(to);
        toArray.add(to);
        toArray.add(8.1);
        JsonArray uv = new JsonArray();
        uv.add(0);
        uv.add(0);
        uv.add(1);
        uv.add(1);
        JsonObject face = new JsonObject();
        face.add("uv", uv);
        face.addProperty("texture", "#empty");
        JsonObject faces = new JsonObject();
        faces.add("north", face);
        JsonObject element = new JsonObject();
        element.add("from", fromArray);
        element.add("to", toArray);
        element.add("faces", faces);
        return element;
    }

    private static byte @NotNull [] json(@NotNull JsonObject json) {
        return json.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * An item drawn at an offset from its body's slot.
     *
     * @param item The item model, such as {@code minecraft:stone}.
     * @param dx   The offset of its centre to the right, in GUI pixels.
     * @param dy   The offset of its centre upwards, in GUI pixels.
     * @param pose Its size and rotation.
     */
    public record RealItem(@NotNull Key item, int dx, int dy, @NotNull RealItemPose pose) {

        /**
         * A 16 px item with its model's rotation.
         *
         * @param item The item model.
         * @param dx   The offset to the right, in GUI pixels.
         * @param dy   The offset upwards, in GUI pixels.
         */
        public RealItem(@NotNull Key item, int dx, int dy) {
            this(item, dx, dy, RealItemPose.DEFAULT);
        }
    }

    /**
     * @param files    The files to add to the pack.
     * @param failures The items that were not written, with the reason.
     */
    public record Result(@NotNull SortedMap<String, byte[]> files, @NotNull Map<RealItem, String> failures) {
    }

    private static final class MissingModel extends RuntimeException {

        private MissingModel(@NotNull String model) {
            super(model, null, false, false);
        }
    }
}
