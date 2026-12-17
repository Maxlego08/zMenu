package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpecialModelsTest {

    private static final double EPSILON = 1e-9;

    private static @NotNull JsonObject json(@NotNull String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private static double @NotNull [] bounds(@NotNull List<BlockModel.Quad> quads) {
        double[] bounds = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (BlockModel.Quad quad : quads) {
            for (double[] point : quad.points()) {
                for (int axis = 0; axis < 3; axis++) {
                    bounds[axis] = Math.min(bounds[axis], point[axis]);
                    bounds[axis + 3] = Math.max(bounds[axis + 3], point[axis]);
                }
            }
        }
        return bounds;
    }

    @Test
    void theRemainingSpecialsAreDrawn() {
        assertEquals("minecraft:entity/enderdragon/dragon",
                SpecialModels.of(json("{\"type\":\"minecraft:head\",\"kind\":\"dragon\"}")).orElseThrow().textures().get("entity"));
        assertEquals("minecraft:entity/piglin/piglin",
                SpecialModels.of(json("{\"type\":\"minecraft:head\",\"kind\":\"piglin\"}")).orElseThrow().textures().get("entity"));
        assertEquals("minecraft:entity/conduit/base",
                SpecialModels.of(json("{\"type\":\"minecraft:conduit\"}")).orElseThrow().textures().get("entity"));
        SpecialModels.Special pot = SpecialModels.of(json("{\"type\":\"minecraft:decorated_pot\"}")).orElseThrow();
        assertEquals("minecraft:entity/decorated_pot/decorated_pot_side", pot.textures().get("side"));
        SpecialModels.Special statue = SpecialModels.of(json("""
                {"type":"minecraft:copper_golem_statue","pose":"standing","texture":"minecraft:textures/entity/copper_golem/copper_golem_oxidized.png"}""")).orElseThrow();
        assertEquals("minecraft:entity/copper_golem/copper_golem_oxidized", statue.textures().get("entity"));
        assertTrue(SpecialModels.of(json("{\"type\":\"minecraft:copper_golem_statue\",\"pose\":\"sitting\"}")).isEmpty());
    }

    @Test
    void aSpecialBaseWithTheLegacyBuiltinEntityParentIsDrawn() {
        java.util.Map<String, String> files = java.util.Map.of(
                "assets/minecraft/items/shield.json", """
                        {"model":{"type":"range_dispatch","property":"custom_model_data","index":0,"fallback":{"type":"minecraft:special",
                        "base":"minecraft:item/shield","model":{"type":"minecraft:shield"}},"entries":[]}}""",
                "assets/minecraft/models/item/shield.json", """
                        {"parent":"builtin/entity","gui_light":"front","textures":{"particle":"ia:451"},
                        "display":{"gui":{"rotation":[15,-25,-5],"translation":[2,3,0],"scale":[0.65,0.65,0.65]}}}""",
                "assets/minecraft/models/item/plain.json", """
                        {"parent":"builtin/entity"}""");
        IconAssets assets = new IconAssets() {
            @Override
            public @NotNull java.util.Optional<JsonObject> json(@NotNull String path) {
                return java.util.Optional.ofNullable(files.get(path)).map(SpecialModelsTest::json);
            }

            @Override
            public @NotNull java.util.Optional<java.awt.image.BufferedImage> texture(@NotNull net.kyori.adventure.key.Key texture) {
                return java.util.Optional.empty();
            }
        };
        ModelLoader models = new ModelLoader(assets);

        ItemModelResolver.ResolvedItem shield = new ItemModelResolver(assets, models).resolve(net.kyori.adventure.key.Key.key("minecraft", "shield")).orElseThrow();

        assertTrue(shield.complete(), () -> shield.skipped().toString());
        assertEquals(1, shield.layers().size());
        assertArrayEquals(new double[]{15, -25, -5}, models.loadBase(ModelLoader.key("minecraft:item/shield")).orElseThrow().gui().rotation(), EPSILON);
        assertTrue(models.load(ModelLoader.key("minecraft:item/plain")).isEmpty(), "a model drawn by code stays unknown outside a special base");
    }

    @Test
    void aPoseMovesTurnsThenScalesAsAModelPart() {
        assertArrayEquals(new double[]{-1, -2, 3}, SpecialModels.pose(0, 0, 0, 0, 0, Math.PI, 1).point(1, 2, 3), EPSILON);
        assertArrayEquals(new double[]{10.5, 21, 31.5}, SpecialModels.pose(10, 20, 30, 0, 0, 0, 0.5).point(1, 2, 3), EPSILON);
        assertArrayEquals(new double[]{0, 0, -1}, SpecialModels.pose(0, 0, 0, Math.PI / 2, 0, 0, 1).point(0, -1, 0), EPSILON);
    }

    @Test
    void aMirroredBoxShowsTheOppositeSideOnEachSide() {
        List<BlockModel.Quad> plain = new java.util.ArrayList<>();
        SpecialModels.cube(plain, 64, 64, 0, 0, -5, 0, 0, 2, 4, 6);
        List<BlockModel.Quad> mirrored = SpecialModels.mirrored(64, 64, 0, 0, -5, 0, 0, 2, 4, 6);
        assertArrayEquals(bounds(plain), bounds(mirrored), EPSILON);
        BlockModel.Quad west = plain.stream().filter(quad -> quad.direction() == BlockModel.Direction.WEST).findFirst().orElseThrow();
        BlockModel.Quad east = mirrored.stream().filter(quad -> quad.direction() == BlockModel.Direction.EAST).findFirst().orElseThrow();
        for (double[] point : east.points()) assertEquals(-3, point[0], EPSILON);
        Set<String> westUvs = java.util.Arrays.stream(west.uvs()).map(java.util.Arrays::toString).collect(Collectors.toSet());
        Set<String> eastUvs = java.util.Arrays.stream(east.uvs()).map(java.util.Arrays::toString).collect(Collectors.toSet());
        assertEquals(westUvs, eastUvs);
    }

    @Test
    void theDecoratedPotStandsInItsBlock() {
        List<BlockModel.Quad> quads = SpecialModels.decoratedPot();
        double[] bounds = bounds(quads);
        assertArrayEquals(new double[]{1, 0, 1, 15, 19.9, 15}, bounds, 1e-6);
        List<BlockModel.Quad> sides = quads.stream().filter(quad -> quad.texture().equals("#side")).toList();
        assertEquals(4, sides.size());
        assertEquals(EnumSet.of(BlockModel.Direction.NORTH, BlockModel.Direction.SOUTH, BlockModel.Direction.WEST, BlockModel.Direction.EAST),
                sides.stream().map(BlockModel.Quad::direction).collect(Collectors.toCollection(() -> EnumSet.noneOf(BlockModel.Direction.class))));
    }

    @Test
    void theStatueIsTurnedOverAsTheClientDoes() {
        List<BlockModel.Quad> quads = SpecialModels.copperGolem();
        assertEquals(9 * 6, quads.size());
        double[] bounds = bounds(quads);
        assertEquals(0, bounds[1], 0.05);
        assertEquals(24, bounds[4], 0.05);
    }

    @Test
    void theDragonHeadIsScaledWithItsJawOpen() {
        List<BlockModel.Quad> quads = SpecialModels.dragonHead();
        assertEquals(7 * 6, quads.size());
        double[] bounds = bounds(quads);
        assertEquals(-6, bounds[0], EPSILON);
        assertEquals(6, bounds[3], EPSILON);
        assertEquals(36, SpecialModels.piglinHead().size());
    }
}
