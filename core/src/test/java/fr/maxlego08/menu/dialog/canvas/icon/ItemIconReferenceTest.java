package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Bakes items made of synthetic models and textures and compares them, pixel by pixel, with the reference
 * images in {@code src/test/resources/item-icons/}. Each face texture shows its orientation (a light corner at
 * its top left), so a turned, flipped or swapped face changes the image.
 * <p>
 * After a deliberate change to baking, write the references again with {@code -Dzmenu.icons.update=true}
 * and look at them before committing.
 */
class ItemIconReferenceTest {

    private static final Path REFERENCES = Path.of("src", "test", "resources", "item-icons");
    private static final int SIZE = 64;

    private static final class Assets implements IconAssets {

        private final Map<String, String> files = new HashMap<>();
        private final Map<Key, BufferedImage> textures = new HashMap<>();

        Assets json(String path, String json) {
            this.files.put(path, json);
            return this;
        }

        Assets texture(String key, BufferedImage image) {
            this.textures.put(Key.key(key + ".png"), image);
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

    /**
     * A square texture of one color with a light corner at its top left and a dark border at its bottom.
     */
    private static @NotNull BufferedImage marked(int size, int rgb) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int color = rgb;
                if (x < size / 4 && y < size / 4) color = 0xFFFFFF;
                else if (y >= size - size / 8) color = 0x202020;
                image.setRGB(x, y, 0xFF000000 | color);
            }
        }
        return image;
    }

    private static @NotNull BufferedImage gem() {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (Math.abs(x - 7.5) + Math.abs(y - 7.5) <= 6.5) image.setRGB(x, y, x < 8 && y < 8 ? 0xFFFF8080 : 0xFFC02020);
            }
        }
        return image;
    }

    private static @NotNull Assets assets() {
        Assets assets = new Assets()
                .texture("minecraft:block/marked", marked(16, 0x4080C0))
                .texture("minecraft:block/top", marked(16, 0x40A040))
                .texture("minecraft:block/gray", marked(16, 0x909090))
                .texture("minecraft:item/gem", gem())
                .texture("minecraft:entity/chest/normal", marked(64, 0xA06020))
                .texture("minecraft:colormap/grass", marked(256, 0x80C040))
                .texture("minecraft:colormap/foliage", marked(256, 0x60A030));
        assets.json("assets/minecraft/models/block/block.json", """
                {"gui_light":"side","display":{"gui":{"rotation":[30,225,0],"scale":[0.625,0.625,0.625]}}}""");
        assets.json("assets/minecraft/models/block/cube.json", """
                {"parent":"block/block","elements":[{"from":[0,0,0],"to":[16,16,16],"faces":{
                "down":{"texture":"#down"},"up":{"texture":"#up"},"north":{"texture":"#north"},
                "south":{"texture":"#south"},"west":{"texture":"#west"},"east":{"texture":"#east"}}}]}""");
        assets.json("assets/minecraft/models/block/cube_top.json", """
                {"parent":"block/cube","textures":{"up":"block/top","down":"block/marked","north":"block/marked",
                "south":"block/marked","west":"block/marked","east":"block/marked"}}""");
        assets.json("assets/minecraft/models/block/step.json", """
                {"parent":"block/block","textures":{"side":"block/marked","top":"block/top"},"elements":[
                {"from":[0,0,0],"to":[16,8,16],"faces":{"up":{"texture":"#top"},"north":{"texture":"#side"},
                "south":{"texture":"#side"},"west":{"texture":"#side"},"east":{"texture":"#side"}}},
                {"from":[8,8,0],"to":[16,16,16],"faces":{"up":{"texture":"#top","rotation":90},
                "north":{"uv":[0,0,8,8],"texture":"#side"},"south":{"uv":[8,0,16,8],"texture":"#side"},
                "west":{"texture":"#side"},"east":{"texture":"#side"}}}]}""");
        assets.json("assets/minecraft/models/block/tinted.json", """
                {"parent":"block/block","textures":{"all":"block/gray"},"elements":[{"from":[0,0,0],"to":[16,16,16],
                "faces":{"up":{"texture":"#all","tintindex":0},"north":{"texture":"#all"},"east":{"texture":"#all"}}}]}""");
        assets.json("assets/minecraft/models/item/generated.json", """
                {"parent":"builtin/generated","gui_light":"front"}""");
        assets.json("assets/minecraft/models/item/gem.json", """
                {"parent":"item/generated","textures":{"layer0":"item/gem"}}""");
        assets.json("assets/minecraft/models/item/chest.json", """
                {"parent":"block/block"}""");
        assets.json("assets/minecraft/items/cube_top.json", """
                {"model":{"type":"model","model":"block/cube_top"}}""");
        assets.json("assets/minecraft/items/step.json", """
                {"model":{"type":"model","model":"block/step"}}""");
        assets.json("assets/minecraft/items/tinted.json", """
                {"model":{"type":"model","model":"block/tinted","tints":[{"type":"constant","value":-12533696}]}}""");
        assets.json("assets/minecraft/items/gem.json", """
                {"model":{"type":"model","model":"item/gem"}}""");
        assets.json("assets/minecraft/items/chest.json", """
                {"model":{"type":"special","base":"item/chest","model":{"type":"chest","texture":"normal"}}}""");
        return assets;
    }

    @ParameterizedTest
    @ValueSource(strings = {"cube_top", "step", "tinted", "gem", "chest"})
    void anIconMatchesItsReference(String id) throws IOException {
        Assets assets = assets();
        ItemModelResolver.ResolvedItem item = new ItemModelResolver(assets, new ModelLoader(assets)).resolve(Key.key(id)).orElseThrow();
        assertTrue(item.complete(), id + " resolves completely: " + item.skipped());
        BufferedImage image = new IconRasterizer(SIZE, assets::texture).draw(item.layers(), missing -> {
            throw new AssertionError(id + " has a face without texture: " + missing);
        });

        Path reference = REFERENCES.resolve(id + ".png");
        if (Boolean.getBoolean("zmenu.icons.update")) {
            Files.createDirectories(REFERENCES);
            ImageIO.write(image, "png", reference.toFile());
            return;
        }
        BufferedImage expected;
        try (InputStream input = ItemIconReferenceTest.class.getResourceAsStream("/item-icons/" + id + ".png")) {
            assertNotNull(input, "no reference image for " + id + ": run with -Dzmenu.icons.update=true");
            expected = ImageIO.read(input);
        }
        assertEquals(expected.getWidth(), image.getWidth());
        int different = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (expected.getRGB(x, y) != image.getRGB(x, y)) different++;
            }
        }
        if (different > 0) {
            Path actual = Path.of("build", "item-icons-actual", id + ".png");
            Files.createDirectories(actual.getParent());
            ImageIO.write(image, "png", actual.toFile());
        }
        assertEquals(0, different, id + ": pixels differ from the reference, see build/item-icons-actual/" + id + ".png");
    }
}
