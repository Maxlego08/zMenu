package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.dialog.canvas.glyph.MinecraftItemGlyphProvider;
import fr.maxlego08.menu.dialog.canvas.vanilla.VanillaAssets;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemIconModelsTest {

    private static final class Assets implements IconAssets {

        private final Map<String, String> files = new HashMap<>();
        private final Map<Key, BufferedImage> textures = new HashMap<>();

        Assets file(String path, String json) {
            this.files.put("assets/minecraft/" + path, json);
            return this;
        }

        @Override
        public @NotNull Optional<JsonObject> json(@NotNull String path) {
            return Optional.ofNullable(this.files.get(path)).map(text -> JsonParser.parseString(text).getAsJsonObject());
        }

        @Override
        public @NotNull Optional<BufferedImage> texture(@NotNull Key texture) {
            return Optional.ofNullable(this.textures.get(texture));
        }
    }

    private static Assets blocks() {
        return new Assets()
                .file("models/block/block.json", """
                        {"gui_light":"side","display":{"gui":{"rotation":[30,225,0],"scale":[0.625,0.625,0.625]}}}""")
                .file("models/block/cube_all.json", """
                        {"parent":"block/block","elements":[{"from":[0,0,0],"to":[16,16,16],"faces":{
                        "up":{"texture":"#all","tintindex":0},"north":{"texture":"#all"},"east":{"uv":[0,0,8,8],"texture":"#all","rotation":90}}}]}""")
                .file("models/block/stone.json", """
                        {"parent":"minecraft:block/cube_all","textures":{"all":"minecraft:block/stone"}}""")
                .file("models/item/generated.json", """
                        {"parent":"builtin/generated","gui_light":"front"}""")
                .file("models/item/diamond.json", """
                        {"parent":"item/generated","textures":{"layer0":"item/diamond","layer1":"#layer0"}}""");
    }

    @Test
    void aModelGetsItsParentsTexturesAndDisplay() {
        BlockModel stone = new ModelLoader(blocks()).load(Key.key("block/stone")).orElseThrow();
        assertEquals("minecraft:block/stone", stone.texture("#all"));
        assertEquals(BlockModel.GuiLight.SIDE, stone.guiLight());
        assertEquals(225, stone.gui().rotation()[1]);
        assertEquals(1, stone.elements().size());
        BlockModel.Face east = stone.elements().getFirst().faces().get(BlockModel.Direction.EAST);
        assertEquals(90, east.rotation());
        assertEquals(8, east.uv()[2]);
        assertEquals(0, stone.elements().getFirst().faces().get(BlockModel.Direction.UP).tintIndex());
        assertFalse(stone.generated());
    }

    @Test
    void aGeneratedModelIsOneFlatElementPerLayer() {
        BlockModel diamond = new ModelLoader(blocks()).load(Key.key("item/diamond")).orElseThrow();
        assertTrue(diamond.generated());
        assertEquals(BlockModel.GuiLight.FRONT, diamond.guiLight());
        assertEquals(2, diamond.elements().size());
        assertEquals("minecraft:item/diamond", diamond.texture(diamond.elements().get(1).faces().get(BlockModel.Direction.SOUTH).texture()));
    }

    @Test
    void aMissingParentGivesNoModel() {
        Assets assets = blocks().file("models/block/broken.json", "{\"parent\":\"block/nowhere\"}");
        assertTrue(new ModelLoader(assets).load(Key.key("block/broken")).isEmpty());
    }

    @Test
    void anItemTakesFallbacksCompositesAndDefaultTints() {
        BufferedImage grass = new BufferedImage(256, 256, BufferedImage.TYPE_INT_RGB);
        grass.setRGB(127, 127, 0x91BD59);
        Assets assets = blocks().file("items/stone.json", """
                {"model":{"type":"minecraft:select","property":"minecraft:local_time","pattern":"MM-dd","cases":[],
                "fallback":{"type":"minecraft:composite","models":[
                {"type":"minecraft:model","model":"minecraft:block/stone","tints":[{"type":"minecraft:grass","temperature":0.5,"downfall":1.0}]},
                {"type":"minecraft:model","model":"minecraft:block/stone","tints":[{"type":"minecraft:dye","default":-6265536}],
                "transformation":{"translation":[0,0,1],"left_rotation":[0,0,0,1],"scale":[1,1,1],"right_rotation":[0,0,0,1]}},
                {"type":"minecraft:special","base":"minecraft:item/chest","model":{"type":"minecraft:chest","texture":"minecraft:normal"}}]}}}""");
        assets.textures.put(Key.key("colormap/grass.png"), grass);
        ItemModelResolver.ResolvedItem item = new ItemModelResolver(assets, new ModelLoader(assets)).resolve(Key.key("stone")).orElseThrow();
        assertEquals(2, item.layers().size());
        assertEquals(0x91BD59, item.layers().get(0).tint(0));
        assertEquals(-6265536 & 0xFFFFFF, item.layers().get(1).tint(0));
        assertEquals(0xFFFFFF, item.layers().get(1).tint(3));
        assertEquals(Transform.translation(0, 0, 1), item.layers().get(1).local());
        assertEquals(List.of("special chest"), item.skipped());
        assertFalse(item.complete());
    }

    @Test
    void aBlockIsLitLikeTheInventory() {
        BlockModel stone = new ModelLoader(blocks()).load(Key.key("block/stone")).orElseThrow();
        Transform view = new ItemModelResolver.Layer(stone, Transform.IDENTITY, List.of()).view();
        double top = light(view, BlockModel.Direction.UP);
        double left = light(view, BlockModel.Direction.EAST);
        double right = light(view, BlockModel.Direction.NORTH);
        assertEquals(1.0, top, 0.01);
        assertEquals(0.65, left, 0.02);
        assertEquals(0.40, right, 0.02);
        double[] east = view.point(16, 8, 8);
        double[] north = view.point(8, 8, 0);
        assertTrue(east[0] < 0, "the east face is the left one on screen");
        assertTrue(north[0] > 0, "the north face is the right one on screen");
    }

    @Test
    void aCubeIsDrawnWithALighterLeftSide() {
        BufferedImage grey = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) grey.setRGB(x, y, 0xFFC8C8C8);
        Assets assets = blocks().file("models/block/plain.json", """
                {"parent":"block/block","textures":{"all":"block/grey"},"elements":[{"from":[0,0,0],"to":[16,16,16],"faces":{
                "up":{"texture":"#all"},"north":{"texture":"#all"},"south":{"texture":"#all"},"east":{"texture":"#all"},"west":{"texture":"#all"},"down":{"texture":"#all"}}}]}""");
        assets.textures.put(Key.key("block/grey.png"), grey);
        BlockModel model = new ModelLoader(assets).load(Key.key("block/plain")).orElseThrow();
        BufferedImage icon = new IconRasterizer(64, assets::texture).draw(List.of(new ItemModelResolver.Layer(model, Transform.IDENTITY, List.of())), missing -> {
            throw new AssertionError("missing " + missing);
        });
        int top = icon.getRGB(32, 14) & 0xFF;
        int left = icon.getRGB(18, 40) & 0xFF;
        int right = icon.getRGB(46, 40) & 0xFF;
        assertEquals(0, icon.getRGB(1, 1) >>> 24, "the corner stays transparent");
        assertEquals(200, top, 2);
        assertEquals(130, left, 4);
        assertEquals(80, right, 4);
    }

    @Test
    void theItemIconProviderIsFoundByItsReferencePrefix() {
        MinecraftItemGlyphProvider provider = new MinecraftItemGlyphProvider(
                new VanillaAssets(Path.of("build", "no-vanilla"), "0.0"), () -> true);
        assertEquals(ZMenuKeys.parse(MinecraftItemGlyphProvider.PREFIX), provider.key());
    }

    @Test
    void aFlatItemIsFullyLit() {
        assertEquals(1.0, GuiLighting.brightness(BlockModel.GuiLight.FRONT, true, new double[]{0, 0, 1}));
    }

    @Test
    void anItemOfAPackNamespaceResolvesItsModelAndVanillaParents() {
        Assets assets = blocks();
        assets.files.put("assets/nexo/items/ruby.json", """
                {"model":{"type":"minecraft:model","model":"nexo:item/ruby"}}""");
        assets.files.put("assets/nexo/models/item/ruby.json", """
                {"parent":"minecraft:item/generated","textures":{"layer0":"nexo:item/ruby"}}""");
        ItemModelResolver.ResolvedItem ruby = new ItemModelResolver(assets, new ModelLoader(assets)).resolve(Key.key("nexo", "ruby")).orElseThrow();
        assertTrue(ruby.complete());
        assertEquals("nexo:item/ruby", ruby.layers().getFirst().model().texture("#layer0"));
    }

    @Test
    void aGrayscalePngKeepsItsRawLevels() throws Exception {
        java.awt.image.BufferedImage gray = new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_BYTE_GRAY);
        gray.getRaster().setSample(0, 0, 0, 125);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(gray, "png", bytes);
        java.awt.image.BufferedImage read = fr.maxlego08.menu.common.canvas.TextureMetrics.read(bytes.toByteArray());
        assertEquals(0xFF7D7D7D, read.getRGB(0, 0));
    }

    private static double light(Transform view, BlockModel.Direction face) {
        double[] normal = view.normal(face.x(), face.y(), face.z());
        return GuiLighting.brightness(BlockModel.GuiLight.SIDE, true, normal);
    }
}
