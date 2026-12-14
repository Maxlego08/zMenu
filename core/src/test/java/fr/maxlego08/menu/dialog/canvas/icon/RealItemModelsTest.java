package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.maxlego08.menu.api.dialog.canvas.RealItemPose;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RealItemModelsTest {

    private static final double EPSILON = 1e-9;

    private static final class Assets implements IconAssets {

        private final Map<String, String> files = new HashMap<>();

        Assets file(String path, String json) {
            this.files.put("assets/" + path, json);
            return this;
        }

        @Override
        public @NotNull Optional<JsonObject> json(@NotNull String path) {
            return Optional.ofNullable(this.files.get(path)).map(text -> JsonParser.parseString(text).getAsJsonObject());
        }

        @Override
        public @NotNull Optional<BufferedImage> texture(@NotNull Key texture) {
            return Optional.empty();
        }
    }

    private static Assets assets() {
        return new Assets()
                .file("minecraft/models/block/block.json", """
                        {"gui_light":"side","display":{"gui":{"rotation":[30,225,0],"translation":[0,1,0],"scale":[0.625,0.625,0.625]}}}""")
                .file("minecraft/models/block/cube_all.json", """
                        {"parent":"block/block","elements":[]}""")
                .file("minecraft/models/block/stone.json", """
                        {"parent":"minecraft:block/cube_all","textures":{"all":"minecraft:block/stone"}}""")
                .file("minecraft/items/stone.json", """
                        {"model":{"type":"minecraft:model","model":"minecraft:block/stone"}}""")
                .file("minecraft/models/item/generated.json", """
                        {"parent":"builtin/generated","gui_light":"front"}""")
                .file("minecraft/models/item/diamond.json", """
                        {"parent":"item/generated","textures":{"layer0":"item/diamond"}}""")
                .file("minecraft/items/diamond.json", """
                        {"model":{"type":"model","model":"item/diamond"},"hand_animation_on_swap":false}""")
                .file("minecraft/models/item/template_chest.json", """
                        {"display":{"gui":{"rotation":[30,45,0],"scale":[0.625,0.625,0.625]}}}""")
                .file("minecraft/models/item/chest.json", """
                        {"parent":"minecraft:item/template_chest"}""")
                .file("minecraft/items/chest.json", """
                        {"model":{"type":"minecraft:select","property":"minecraft:local_time","pattern":"MM-dd","cases":[{"when":["12-24"],
                        "model":{"type":"minecraft:special","base":"minecraft:item/chest","model":{"type":"minecraft:chest","texture":"minecraft:christmas"}}}],
                        "fallback":{"type":"minecraft:special","base":"minecraft:item/chest","model":{"type":"minecraft:chest","texture":"minecraft:normal"}}}}""")
                .file("minecraft/models/item/leather_helmet.json", """
                        {"parent":"item/generated","textures":{"layer0":"item/leather_helmet"}}""")
                .file("minecraft/items/leather_helmet.json", """
                        {"model":{"type":"minecraft:model","model":"minecraft:item/leather_helmet","tints":[{"type":"minecraft:dye","default":-6265536}]}}""")
                .file("minecraft/items/scaled_diamond.json", """
                        {"model":{"type":"minecraft:composite","transformation":{"translation":[0,0,0],"left_rotation":[0,0,0,1],"scale":[2,2,2],"right_rotation":[0,0,0,1]},
                        "models":[{"type":"minecraft:model","model":"minecraft:item/diamond","transformation":{"translation":[0.25,0,0],"left_rotation":[0,0,0,1],"scale":[1,1,1],"right_rotation":[0,0,0,1]}}]}}""")
                .file("minecraft/items/shifted_diamond.json", """
                        {"model":{"type":"minecraft:model","model":"minecraft:item/diamond","transformation":{"translation":[0.5,0,0],"scale":[1,2,1]}}}""")
                .file("shop/models/item/cap.json", """
                        {"parent":"minecraft:block/block","textures":{"all":"shop:item/cap"}}""")
                .file("shop/items/cap.json", """
                        {"model":{"type":"minecraft:model","model":"shop:item/cap"}}""")
                .file("minecraft/items/broken.json", """
                        {"model":{"type":"minecraft:model","model":"minecraft:item/missing"}}""");
    }

    private static RealItemModels.Result write(Key item, int dx, int dy) {
        return new RealItemModels(assets()).write(List.of(new RealItemModels.RealItem(item, dx, dy)));
    }

    private static JsonObject definition(RealItemModels.Result result, Key item, int dx, int dy) {
        Key key = RealItemModels.itemModel(item, dx, dy);
        String path = "assets/" + key.namespace() + "/items/" + key.value() + ".json";
        byte[] bytes = result.files().get(path);
        assertTrue(bytes != null, () -> "no file " + path + " in " + result.files().keySet());
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static JsonObject moved(JsonObject definition) {
        return definition.getAsJsonObject("model").getAsJsonArray("models").get(0).getAsJsonObject();
    }

    private static Transform display(double rx, double ry, double scale) {
        return Transform.rotation('x', rx).then(Transform.rotation('y', ry)).then(Transform.scale(scale, scale, scale));
    }

    /**
     * Checks that the translation of a node, seen through its GUI display, moves it by the offset on screen.
     */
    private static void assertMovedOnScreen(Transform display, JsonObject node, int dx, int dy) {
        double[] translation = Transform.vector(node.getAsJsonObject("transformation").get("translation"), 3, 0);
        double[] screen = display.point(translation[0], translation[1], translation[2]);
        assertArrayEquals(new double[]{dx / 16.0, dy / 16.0, 0}, screen, EPSILON);
    }

    @Test
    void aBlockIsMovedOnScreenThroughItsGuiDisplay() {
        RealItemModels.Result result = write(Key.key("minecraft:stone"), 160, -12);
        assertTrue(result.failures().isEmpty());

        JsonObject definition = definition(result, Key.key("minecraft:stone"), 160, -12);
        assertTrue(definition.get("oversized_in_gui").getAsBoolean());
        JsonObject composite = definition.getAsJsonObject("model");
        assertEquals("minecraft:composite", composite.get("type").getAsString());
        JsonArray models = composite.getAsJsonArray("models");
        assertEquals(RealItemModels.ANCHOR_MODEL.asString(), models.get(1).getAsJsonObject().get("model").getAsString());
        assertFalse(models.get(1).getAsJsonObject().has("transformation"));

        JsonObject stone = moved(definition);
        assertEquals("minecraft:block/stone", stone.get("model").getAsString());
        assertMovedOnScreen(display(30, 225, 0.625), stone, 160, -12);
        JsonObject transformation = stone.getAsJsonObject("transformation");
        assertEquals("[0,0,0,1]", transformation.get("left_rotation").toString());
        assertEquals("[1,1,1]", transformation.get("scale").toString());

        assertEquals(Key.key("zmenu:real/minecraft/stone/x160_y-12"), RealItemModels.itemModel(Key.key("minecraft:stone"), 160, -12));
        assertEquals(4, result.files().size(), () -> String.join(", ", result.files().keySet()));
        assertTrue(result.files().containsKey("assets/zmenu/models/item/real/anchor.json"));
        JsonObject anchor = JsonParser.parseString(new String(result.files().get("assets/zmenu/models/item/real/anchor.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        for (JsonElement element : anchor.getAsJsonArray("elements")) {
            JsonObject face = element.getAsJsonObject().getAsJsonObject("faces").getAsJsonObject("north");
            assertEquals("[0,0,1,1]", face.get("uv").toString(), "a face without uv takes it from its position, outside the texture");
        }
        assertTrue(result.files().containsKey("assets/zmenu/textures/item/real/empty.png"));
        assertEquals("{\"model\":{\"type\":\"minecraft:empty\"}}", new String(result.files().get("assets/zmenu/items/real/empty.json"), StandardCharsets.UTF_8));
    }

    @Test
    void aFlatItemIsMovedByTheOffsetAndKeepsItsOtherFields() {
        RealItemModels.Result result = write(Key.key("minecraft:diamond"), 20, -120);

        JsonObject definition = definition(result, Key.key("minecraft:diamond"), 20, -120);
        assertFalse(definition.get("hand_animation_on_swap").getAsBoolean());
        assertArrayEquals(new double[]{20 / 16.0, -120 / 16.0, 0},
                Transform.vector(moved(definition).getAsJsonObject("transformation").get("translation"), 3, 0), EPSILON);
    }

    @Test
    void everyCaseOfASpecialModelIsMovedThroughItsBase() {
        RealItemModels.Result result = write(Key.key("minecraft:chest"), 140, -60);

        JsonObject select = moved(definition(result, Key.key("minecraft:chest"), 140, -60));
        JsonObject christmas = select.getAsJsonArray("cases").get(0).getAsJsonObject().getAsJsonObject("model");
        JsonObject normal = select.getAsJsonObject("fallback");
        assertEquals("minecraft:item/chest", christmas.get("base").getAsString());
        assertMovedOnScreen(display(30, 45, 0.625), christmas, 140, -60);
        assertMovedOnScreen(display(30, 45, 0.625), normal, 140, -60);
        assertFalse(select.has("transformation"));
        assertFalse(christmas.getAsJsonObject("model").has("transformation"));
    }

    @Test
    void anExistingTranslationIsKept() {
        JsonObject node = moved(definition(write(Key.key("minecraft:shifted_diamond"), 32, 0), Key.key("minecraft:shifted_diamond"), 32, 0));
        JsonObject transformation = node.getAsJsonObject("transformation");
        assertEquals("[2.5,0.0,0.0]", transformation.get("translation").toString());
        assertEquals("[1,2,1]", transformation.get("scale").toString());
    }

    @Test
    void aNodeInsideATransformedNodeIsMovedOnScreenByTheOffset() {
        JsonObject composite = moved(definition(write(Key.key("minecraft:scaled_diamond"), 40, 16), Key.key("minecraft:scaled_diamond"), 40, 16));
        Transform outer = Transform.read(composite.get("transformation"));
        JsonObject diamond = composite.getAsJsonArray("models").get(0).getAsJsonObject();
        Transform inner = Transform.read(diamond.get("transformation"));
        assertTrue(diamond.get("transformation").isJsonArray());

        Transform before = Transform.scale(2, 2, 2).then(Transform.translation(0.25, 0, 0));
        double[] origin = before.point(0, 0, 0);
        double[] moved = outer.then(inner).point(0, 0, 0);
        assertArrayEquals(new double[]{origin[0] + 40 / 16.0, origin[1] + 1, origin[2]}, moved, EPSILON);
    }

    @Test
    void tintsAreKept() {
        JsonObject model = moved(definition(write(Key.key("minecraft:leather_helmet"), 0, 40), Key.key("minecraft:leather_helmet"), 0, 40));
        assertEquals("[{\"type\":\"minecraft:dye\",\"default\":-6265536}]", model.getAsJsonArray("tints").toString());
    }

    @Test
    void anItemOfAPackFollowsItsParentsInOtherNamespaces() {
        JsonObject cap = moved(definition(write(Key.key("shop:cap"), -40, 0), Key.key("shop:cap"), -40, 0));
        assertEquals("shop:item/cap", cap.get("model").getAsString());
        assertMovedOnScreen(display(30, 225, 0.625), cap, -40, 0);
    }

    @Test
    void anItemThatCannotBeReadIsAFailureWithoutFiles() {
        RealItemModels.Result missing = write(Key.key("minecraft:unknown"), 40, 0);
        assertTrue(missing.files().isEmpty());
        assertEquals("no item definition for minecraft:unknown", missing.failures().values().iterator().next());

        RealItemModels.Result broken = write(Key.key("minecraft:broken"), 40, 0);
        assertTrue(broken.files().isEmpty());
        assertEquals("model minecraft:item/missing not found", broken.failures().values().iterator().next());
    }

    @Test
    void severalItemsShareTheAnchor() {
        RealItemModels.Result result = new RealItemModels(assets()).write(List.of(
                new RealItemModels.RealItem(Key.key("minecraft:stone"), 40, 0),
                new RealItemModels.RealItem(Key.key("minecraft:stone"), 60, 0),
                new RealItemModels.RealItem(Key.key("minecraft:broken"), 40, 0)));

        assertEquals(1, result.failures().size());
        assertEquals(5, result.files().size(), () -> String.join(", ", result.files().keySet()));
    }

    @Test
    void eachFileIsReadOnceAndSharedModelsGiveTheSameFiles() {
        Assets assets = assets();
        Map<String, Integer> reads = new HashMap<>();
        IconAssets counting = new IconAssets() {
            @Override
            public @NotNull Optional<JsonObject> json(@NotNull String path) {
                reads.merge(path, 1, Integer::sum);
                return assets.json(path);
            }

            @Override
            public @NotNull Optional<BufferedImage> texture(@NotNull Key texture) {
                return Optional.empty();
            }
        };
        List<RealItemModels.RealItem> items = List.of(
                new RealItemModels.RealItem(Key.key("minecraft:stone"), 40, 0),
                new RealItemModels.RealItem(Key.key("minecraft:stone"), 60, 0),
                new RealItemModels.RealItem(Key.key("shop:cap"), 40, 0));

        RealItemModels.Result together = new RealItemModels(counting).write(items);

        assertTrue(reads.values().stream().allMatch(count -> count == 1), reads::toString);
        assertTrue(reads.containsKey("assets/minecraft/models/block/block.json"));
        for (RealItemModels.RealItem item : items) {
            String path = RealItemModels.definitionPath(item);
            assertArrayEquals(new RealItemModels(assets()).write(List.of(item)).files().get(path), together.files().get(path));
        }
    }

    @Test
    void theFilesOfAVersionComeFromItsPackFirst() {
        RealItemModels.RealItem stone = new RealItemModels.RealItem(Key.key("minecraft:stone"), 40, 0);
        String path = RealItemModels.definitionPath(stone);
        PackVersionAssets older = new PackVersionAssets(assets(), file -> file.equals("assets/minecraft/items/stone.json")
                ? Optional.of("{\"model\":{\"type\":\"minecraft:model\",\"model\":\"minecraft:item/diamond\"}}".getBytes(StandardCharsets.UTF_8))
                : Optional.empty());
        RealItemModels.Result base = new RealItemModels(assets()).write(List.of(stone));
        RealItemModels.Result version = new RealItemModels(older).write(List.of(stone));

        assertEquals("assets/zmenu/items/real/minecraft/stone/x40_y0.json", path);
        assertTrue(new String(base.files().get(path), StandardCharsets.UTF_8).contains("minecraft:block/stone"));
        assertTrue(new String(version.files().get(path), StandardCharsets.UTF_8).contains("minecraft:item/diamond"));
        assertEquals("{\"model\":{\"type\":\"minecraft:empty\"}}", new String(RealItemModels.emptyDefinition(), StandardCharsets.UTF_8));
    }

    @Test
    void aBrokenFileOfTheVersionsPackReadsAsMissing() {
        PackVersionAssets broken = new PackVersionAssets(assets(), file -> Optional.of("not json".getBytes(StandardCharsets.UTF_8)));
        assertTrue(broken.json("assets/minecraft/items/stone.json").isEmpty());
        PackVersionAssets failing = new PackVersionAssets(assets(), file -> {
            throw new IllegalStateException();
        });
        assertTrue(failing.json("assets/minecraft/items/stone.json").isPresent());
    }

    @Test
    void anInverseUndoesTheTransform() {
        Transform transform = Transform.translation(1, -2, 3).then(Transform.rotation('y', 37)).then(Transform.scale(2, 0.5, 1));
        assertArrayEquals(new double[]{4, 5, 6}, transform.inverse().then(transform).point(4, 5, 6), EPSILON);
    }

    @Test
    void aPosedItemIsScaledAroundItsCentreAndSeenFromTheRotationAsked() {
        Key stone = Key.key("minecraft:stone");
        RealItemPose pose = new RealItemPose(32, List.of(0, 0, 0));
        RealItemModels.Result result = new RealItemModels(assets()).write(List.of(new RealItemModels.RealItem(stone, 40, -20, pose)));
        assertTrue(result.failures().isEmpty(), () -> result.failures().toString());

        Key key = RealItemModels.itemModel(stone, 40, -20, pose);
        assertEquals("real/minecraft/stone/x40_y-20_s32_r0_0_0", key.value());
        byte[] bytes = result.files().get("assets/zmenu/items/" + key.value() + ".json");
        assertTrue(bytes != null, () -> "no posed file in " + result.files().keySet());
        JsonObject node = moved(JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject());
        assertEquals("zmenu:real/lit/minecraft/block/stone", node.get("model").getAsString());
        byte[] lit = result.files().get("assets/zmenu/models/real/lit/minecraft/block/stone.json");
        assertTrue(lit != null, () -> "no front lit model in " + result.files().keySet());
        JsonObject litModel = JsonParser.parseString(new String(lit, StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("minecraft:block/stone", litModel.get("parent").getAsString());
        assertEquals("front", litModel.get("gui_light").getAsString());

        Transform centring = Transform.translation(-0.5, -0.5, -0.5);
        Transform drawn = display(30, 225, 0.625).then(centring).then(Transform.read(node.get("transformation")));
        Transform expected = Transform.translation(40 / 16.0, -20 / 16.0, 0).then(Transform.scale(2, 2, 2)).then(Transform.scale(0.625, 0.625, 0.625))
                .then(centring);
        for (double[] point : new double[][]{{0.5, 0.5, 0.5}, {0, 0, 0}, {1, 0.5, 0.5}, {0.5, 1, 0.5}, {0.3, 0.8, 0.1}}) {
            assertArrayEquals(expected.point(point[0], point[1], point[2]), drawn.point(point[0], point[1], point[2]), 1e-6);
        }
    }

    @Test
    void theDefaultPoseKeepsTheNameOfASlotItem() {
        assertEquals(RealItemModels.itemModel(Key.key("minecraft:stone"), 4, 8), RealItemModels.itemModel(Key.key("minecraft:stone"), 4, 8, RealItemPose.DEFAULT));
        assertEquals("_s24_rm30_45_0", new RealItemPose(24, List.of(-30, 45, 0)).suffix());
    }
}
