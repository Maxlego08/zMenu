package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Evaluates an item model definition ({@code assets/<namespace>/items/<id>.json}) the way the client draws an
 * item that has no special components but its {@code custom_model_data} ({@link ModelData}): {@code select},
 * {@code condition}, {@code range_dispatch} and tints on {@code custom_model_data} read it; otherwise {@code select}
 * takes its fallback, {@code condition} its {@code on_false}, {@code range_dispatch} the entry for a value of 0
 * (else its fallback), and every tint its default. {@code special} models take their geometry from {@link SpecialModels} and their display from their
 * {@code base} model; the kinds it does not draw are left out and reported.
 */
public final class ItemModelResolver {

    private static final int MAX_DEPTH = 32;
    private static final int WHITE = 0xFFFFFF;

    private final IconAssets assets;
    private final ModelLoader models;

    /**
     * @param assets Where the item definitions and models are read from.
     * @param models The model loader.
     */
    public ItemModelResolver(@NotNull IconAssets assets, @NotNull ModelLoader models) {
        this.assets = assets;
        this.models = models;
    }

    /**
     * @param item The item model, such as {@code minecraft:grass_block}.
     * @return What the icon is drawn from, or an empty result if the item has no definition.
     */
    public @NotNull Optional<ResolvedItem> resolve(@NotNull Key item) {
        return this.resolve(item, ModelData.NONE);
    }

    /**
     * @param item The item model, such as {@code minecraft:stick}.
     * @param data The item's {@code custom_model_data}.
     * @return What the icon is drawn from, or an empty result if the item has no definition.
     */
    public @NotNull Optional<ResolvedItem> resolve(@NotNull Key item, @NotNull ModelData data) {
        Optional<JsonObject> definition = this.assets.json("assets/" + item.namespace() + "/items/" + item.value() + ".json");
        if (definition.isEmpty() || !definition.get().has("model")) return Optional.empty();
        List<Layer> layers = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        this.collect(data, definition.get().get("model"), Transform.IDENTITY, layers, skipped, 0);
        return Optional.of(new ResolvedItem(List.copyOf(layers), List.copyOf(skipped)));
    }

    private void collect(@NotNull ModelData data, @Nullable JsonElement json, @NotNull Transform local, @NotNull List<Layer> layers, @NotNull List<String> skipped, int depth) {
        if (json == null || !json.isJsonObject() || depth > MAX_DEPTH) return;
        JsonObject model = json.getAsJsonObject();
        if (!model.has("type")) return;
        Transform transform = model.has("transformation") ? local.then(Transform.read(model.get("transformation"))) : local;
        String type = ModelLoader.key(model.get("type").getAsString()).value();
        switch (type) {
            case "model" -> {
                String reference = model.get("model").getAsString();
                Optional<BlockModel> loaded = this.models.load(ModelLoader.key(reference));
                if (loaded.isEmpty()) {
                    skipped.add("model " + reference);
                    return;
                }
                layers.add(new Layer(loaded.get(), transform, this.tints(model.get("tints"), data)));
            }
            case "composite" -> {
                if (!model.has("models")) return;
                for (JsonElement part : model.getAsJsonArray("models")) this.collect(data, part, transform, layers, skipped, depth + 1);
            }
            case "select" -> {
                JsonElement gui = guiCase(model);
                JsonElement chosen = gui != null ? gui : dataCase(model, data);
                if (chosen != null) this.collect(data, chosen, transform, layers, skipped, depth + 1);
                else if (model.has("fallback")) this.collect(data, model.get("fallback"), transform, layers, skipped, depth + 1);
                else skipped.add("select without fallback");
            }
            case "range_dispatch" -> {
                JsonElement chosen = model.get("fallback");
                double value = isDataProperty(model) ? data.floatAt(index(model)) * (model.has("scale") ? model.get("scale").getAsDouble() : 1) : 0;
                if (model.has("entries")) {
                    double best = Double.NEGATIVE_INFINITY;
                    for (JsonElement entry : model.getAsJsonArray("entries")) {
                        double threshold = entry.getAsJsonObject().get("threshold").getAsDouble();
                        if (threshold <= value && threshold > best) {
                            best = threshold;
                            chosen = entry.getAsJsonObject().get("model");
                        }
                    }
                }
                if (chosen != null) this.collect(data, chosen, transform, layers, skipped, depth + 1);
                else skipped.add("range_dispatch without fallback");
            }
            case "condition" -> {
                boolean flag = isDataProperty(model) && data.flagAt(index(model));
                this.collect(data, model.get(flag ? "on_true" : "on_false"), transform, layers, skipped, depth + 1);
            }
            case "empty", "bundle/selected_item" -> {
            }
            case "special" -> {
                JsonObject special = model.has("model") ? model.getAsJsonObject("model") : new JsonObject();
                String kind = special.has("type") ? ModelLoader.key(special.get("type").getAsString()).value() : "?";
                Optional<SpecialModels.Special> geometry = SpecialModels.of(special);
                Optional<BlockModel> base = model.has("base") ? this.models.loadBase(ModelLoader.key(model.get("base").getAsString())) : Optional.empty();
                if (geometry.isEmpty() || base.isEmpty()) {
                    skipped.add("special " + kind);
                    return;
                }
                BlockModel drawn = new BlockModel(geometry.get().textures(), List.of(),
                        base.get().gui(), base.get().guiLight(), false, geometry.get().quads());
                layers.add(new Layer(drawn, transform, geometry.get().tints()));
            }
            default -> skipped.add("type " + type);
        }
    }

    /**
     * @param json The {@code tints} of a model, or null.
     * @return The tint of each index, as {@code 0xRRGGBB}.
     */
    private static boolean isDataProperty(@NotNull JsonObject model) {
        return model.has("property") && ModelLoader.key(model.get("property").getAsString()).value().equals("custom_model_data");
    }

    private static int index(@NotNull JsonObject model) {
        return model.has("index") ? model.get("index").getAsInt() : 0;
    }

    /**
     * @return The model of the case of a {@code select} on {@code custom_model_data} matching the data's string, or
     * null.
     */
    private static @Nullable JsonElement dataCase(@NotNull JsonObject select, @NotNull ModelData data) {
        if (!isDataProperty(select) || !select.has("cases")) return null;
        String value = data.stringAt(index(select));
        if (value == null) return null;
        for (JsonElement element : select.getAsJsonArray("cases")) {
            JsonObject entry = element.getAsJsonObject();
            JsonElement when = entry.get("when");
            if (when == null) continue;
            if (when.isJsonArray()) {
                for (JsonElement candidate : when.getAsJsonArray()) if (candidate.getAsString().equals(value)) return entry.get("model");
            } else if (when.getAsString().equals(value)) {
                return entry.get("model");
            }
        }
        return null;
    }

    private static @Nullable JsonElement guiCase(@NotNull JsonObject select) {
        if (!select.has("property") || !select.has("cases")) return null;
        if (!select.get("property").getAsString().replace("minecraft:", "").equals("display_context")) return null;
        for (JsonElement element : select.getAsJsonArray("cases")) {
            JsonObject entry = element.getAsJsonObject();
            JsonElement when = entry.get("when");
            if (when == null) continue;
            if (when.isJsonArray()) {
                for (JsonElement value : when.getAsJsonArray()) if (value.getAsString().equals("gui")) return entry.get("model");
            } else if (when.getAsString().equals("gui")) {
                return entry.get("model");
            }
        }
        return null;
    }

    private @NotNull List<Integer> tints(@Nullable JsonElement json, @NotNull ModelData data) {
        if (json == null || !json.isJsonArray()) return List.of();
        JsonArray array = json.getAsJsonArray();
        List<Integer> tints = new ArrayList<>(array.size());
        for (JsonElement tint : array) tints.add(this.tint(tint, data));
        return List.copyOf(tints);
    }

    private int tint(@NotNull JsonElement json, @NotNull ModelData data) {
        if (!json.isJsonObject()) return WHITE;
        JsonObject tint = json.getAsJsonObject();
        try {
            String type = tint.has("type") ? ModelLoader.key(tint.get("type").getAsString()).value() : "";
            return switch (type) {
                case "constant" -> color(tint.get("value"));
                case "grass" -> this.colormap("grass", tint);
                case "foliage" -> this.colormap("foliage", tint);
                case "custom_model_data" -> {
                    Integer color = data.colorAt(index(tint));
                    yield color != null ? color : tint.has("default") ? color(tint.get("default")) : WHITE;
                }
                default -> tint.has("default") ? color(tint.get("default")) : WHITE;
            };
        } catch (RuntimeException exception) {
            return WHITE;
        }
    }

    private static int color(@Nullable JsonElement json) {
        if (json == null) return WHITE;
        if (json.isJsonArray()) {
            double[] rgb = Transform.vector(json, 3, 1);
            return (channel(rgb[0]) << 16) | (channel(rgb[1]) << 8) | channel(rgb[2]);
        }
        return json.getAsInt() & 0xFFFFFF;
    }

    private static int channel(double value) {
        return (int) Math.round(Math.max(0, Math.min(1, value)) * 255);
    }

    /**
     * The color of a biome color map, as the client computes it for an item: the default temperature and
     * downfall of the tint.
     */
    private int colormap(@NotNull String map, @NotNull JsonObject tint) {
        double temperature = clamp(tint.has("temperature") ? tint.get("temperature").getAsDouble() : 0.5);
        double downfall = clamp(tint.has("downfall") ? tint.get("downfall").getAsDouble() : 1) * temperature;
        Optional<BufferedImage> image = this.assets.texture(Key.key(Key.MINECRAFT_NAMESPACE, "colormap/" + map + ".png"));
        if (image.isEmpty()) return WHITE;
        BufferedImage colormap = image.get();
        int x = (int) ((1 - temperature) * (colormap.getWidth() - 1));
        int y = (int) ((1 - downfall) * (colormap.getHeight() - 1));
        return colormap.getRGB(x, y) & 0xFFFFFF;
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    /**
     * What an item icon is drawn from.
     *
     * @param layers  The models, in drawing order.
     * @param skipped What was left out, such as {@code special chest}: the icon is incomplete when not empty.
     */
    public record ResolvedItem(@NotNull List<Layer> layers, @NotNull List<String> skipped) {

        /**
         * @return True if every part of the item could be drawn.
         */
        public boolean complete() {
            return this.skipped.isEmpty() && !this.layers.isEmpty();
        }
    }

    /**
     * One model of an item.
     *
     * @param model The model.
     * @param local The item definition's transformation, in block units (0 to 1), applied before the model's
     *              GUI display.
     * @param tints The tint of each tint index, as {@code 0xRRGGBB}.
     */
    public record Layer(@NotNull BlockModel model, @NotNull Transform local, @NotNull List<Integer> tints) {

        /**
         * @param index A face's tint index.
         * @return Its color, white when the face is not tinted.
         */
        public int tint(int index) {
            return index >= 0 && index < this.tints.size() ? this.tints.get(index) : WHITE;
        }

        /**
         * @return The transform from model units (0 to 16) to the GUI's view of the item, centred on the
         * origin, one block wide, Y up and Z towards the player.
         */
        public @NotNull Transform view() {
            return this.model.gui().transform().then(this.local).then(Transform.scale(1 / 16.0, 1 / 16.0, 1 / 16.0));
        }
    }
}
