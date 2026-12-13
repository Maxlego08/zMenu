package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.maxlego08.menu.dialog.canvas.pack.BuiltPackReader;
import fr.maxlego08.menu.dialog.canvas.pack.PackFormat;
import fr.maxlego08.menu.dialog.canvas.vanilla.VanillaAssets;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.condition.EnabledIfSystemProperties;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Resolves every item of an extracted client jar: {@code -Dzmenu.it.vanilla=<folder holding assets/>}.
 */
@EnabledIfSystemProperty(named = "zmenu.it.vanilla", matches = ".+")
class VanillaItemModelsIT {

    private static @NotNull IconAssets assets(@NotNull Path root) {
        return new IconAssets() {
            @Override
            public @NotNull Optional<JsonObject> json(@NotNull String path) {
                try {
                    Path file = root.resolve(path);
                    return Files.isRegularFile(file) ? Optional.of(JsonParser.parseString(Files.readString(file)).getAsJsonObject()) : Optional.empty();
                } catch (IOException exception) {
                    return Optional.empty();
                }
            }

            @Override
            public @NotNull Optional<BufferedImage> texture(@NotNull Key texture) {
                try {
                    Path file = root.resolve("assets/" + texture.namespace() + "/textures/" + texture.value());
                    return Files.isRegularFile(file) ? Optional.ofNullable(fr.maxlego08.menu.common.canvas.TextureMetrics.read(Files.readAllBytes(file))) : Optional.empty();
                } catch (IOException exception) {
                    return Optional.empty();
                }
            }
        };
    }

    @Test
    void everyItemHasRealItemFiles() throws IOException {
        Path root = Path.of(System.getProperty("zmenu.it.vanilla"));
        List<RealItemModels.RealItem> requests;
        try (Stream<Path> items = Files.list(root.resolve("assets/minecraft/items"))) {
            requests = items.map(file -> new RealItemModels.RealItem(Key.key(file.getFileName().toString().replace(".json", "")), 40, -20)).toList();
        }
        RealItemModels.Result result = new RealItemModels(assets(root)).write(requests);
        System.out.println("real items " + requests.size() + ", files " + result.files().size() + ", failures " + result.failures());
        assertTrue(result.failures().isEmpty(), "every item has its files");
    }

    @Test
    void everyPlainItemResolves() throws IOException {
        Path root = Path.of(System.getProperty("zmenu.it.vanilla"));
        IconAssets assets = assets(root);
        ItemModelResolver resolver = new ItemModelResolver(assets, new ModelLoader(assets));
        Map<String, Integer> skipped = new TreeMap<>();
        int complete = 0;
        int total = 0;
        int missingTextures = 0;
        try (Stream<Path> items = Files.list(root.resolve("assets/minecraft/items"))) {
            for (Path file : items.toList()) {
                String id = file.getFileName().toString().replace(".json", "");
                total++;
                ItemModelResolver.ResolvedItem item = resolver.resolve(Key.key(id)).orElseThrow();
                if (item.complete()) complete++;
                for (String reason : item.skipped()) skipped.merge(reason.startsWith("model ") ? "model" : reason, 1, Integer::sum);
                for (ItemModelResolver.Layer layer : item.layers()) {
                    for (BlockModel.Element element : layer.model().elements()) {
                        for (BlockModel.Face face : element.faces().values()) {
                            String texture = layer.model().texture(face.texture());
                            if (texture == null || assets.texture(Key.key(ModelLoader.key(texture).asString() + ".png")).isEmpty()) missingTextures++;
                        }
                    }
                }
            }
        }
        Path icons = Path.of("build", "item-icons");
        Files.createDirectories(icons);
        IconRasterizer rasterizer = new IconRasterizer(64, assets::texture);
        for (String id : new String[]{"stone", "grass_block", "oak_stairs", "red_bed", "diamond", "oak_fence", "torch", "glass", "lever", "anvil", "chest", "trapped_chest", "ender_chest", "copper_chest", "shulker_box", "red_shulker_box", "shield", "skeleton_skull", "dragon_head", "piglin_head", "conduit", "decorated_pot", "copper_golem_statue", "oxidized_copper_golem_statue"}) {
            ItemModelResolver.ResolvedItem item = resolver.resolve(Key.key(id)).orElseThrow();
            ImageIO.write(rasterizer.draw(item.layers(), missing -> System.out.println(id + ": no texture " + missing)), "png", icons.resolve(id + ".png").toFile());
        }
        System.out.println("items " + total + ", complete " + complete + ", faces without texture " + missingTextures + ", skipped " + skipped);
        assertTrue(complete > total * 0.9, "most items resolve");
    }

    /**
     * Bakes items of a pack plugin's zip over the client's files, as a server with that plugin does:
     * {@code -Dzmenu.it.pack=<zip>;<major>;<item>,<item>...}, each item written as a {@code minecraft-item} glyph
     * path such as {@code stick[cmd=10000]}. The icons are written to {@code build/item-icons/pack}.
     */
    @Test
    @EnabledIfSystemProperties({@EnabledIfSystemProperty(named = "zmenu.it.vanilla", matches = ".+"), @EnabledIfSystemProperty(named = "zmenu.it.pack", matches = ".+")})
    void pluginItemsBakeFromTheirBuiltPack() throws IOException {
        Path client = Path.of(System.getProperty("zmenu.it.vanilla"));
        String[] parts = System.getProperty("zmenu.it.pack").split(";");
        Path zip = Path.of(parts[0]);
        BuiltPackReader reader = new BuiltPackReader(new PackFormat.Format(Integer.parseInt(parts[1]), 0));
        VanillaAssets assets = new VanillaAssets(client.getParent().getParent(), client.getFileName().toString());
        assets.useOverrides(path -> reader.read(zip, path));
        ItemModelResolver resolver = new ItemModelResolver(assets, new ModelLoader(assets));
        IconRasterizer rasterizer = new IconRasterizer(64, assets::texture);
        Path icons = Path.of("build", "item-icons", "pack");
        Files.createDirectories(icons);
        for (String item : parts[2].split(",")) {
            ModelData.Parsed parsed = ModelData.parse(item).orElseThrow();
            ItemModelResolver.ResolvedItem resolved = resolver.resolve(ModelLoader.key(parsed.item()), parsed.data()).orElseThrow();
            assertTrue(resolved.complete(), item + " skipped " + resolved.skipped());
            String name = item.replaceAll("[^a-z0-9_]", "_");
            ImageIO.write(rasterizer.draw(resolved.layers(), missing -> System.out.println(item + ": no texture " + missing)), "png", icons.resolve(name + ".png").toFile());
        }
    }

    /**
     * Writes the real items of {@code zmenu.it.pack} for another format, {@code zmenu.it.older} (such as {@code 46}
     * for 1.21.4), and prints the definitions that differ from the ones of the pack's format: what goes into the
     * overlay of that version.
     */
    @Test
    @EnabledIfSystemProperties({@EnabledIfSystemProperty(named = "zmenu.it.vanilla", matches = ".+"), @EnabledIfSystemProperty(named = "zmenu.it.pack", matches = ".+"),
            @EnabledIfSystemProperty(named = "zmenu.it.older", matches = ".+")})
    void realItemsOfAnotherFormatReadItsOverlays() {
        Path client = Path.of(System.getProperty("zmenu.it.vanilla"));
        String[] parts = System.getProperty("zmenu.it.pack").split(";");
        Path zip = Path.of(parts[0]);
        PackFormat.Format format = new PackFormat.Format(Integer.parseInt(parts[1]), 0);
        PackFormat.Format older = new PackFormat.Format(Integer.parseInt(System.getProperty("zmenu.it.older")), 0);
        BuiltPackReader reader = new BuiltPackReader(format);
        VanillaAssets assets = new VanillaAssets(client.getParent().getParent(), client.getFileName().toString());
        List<RealItemModels.RealItem> items = Arrays.stream(parts[2].split(",")).map(item -> new RealItemModels.RealItem(ModelLoader.key(item), 0, 40)).toList();
        RealItemModels.Result base = new RealItemModels(new PackVersionAssets(assets, path -> reader.read(zip, path, format))).write(items);
        RealItemModels.Result other = new RealItemModels(new PackVersionAssets(assets, path -> reader.read(zip, path, older))).write(items);
        assertTrue(base.failures().isEmpty(), base.failures().toString());
        for (RealItemModels.RealItem item : items) {
            String path = RealItemModels.definitionPath(item);
            byte[] own = other.failures().containsKey(item) ? RealItemModels.emptyDefinition() : other.files().get(path);
            String state = Arrays.equals(own, base.files().get(path)) ? "same" : "differs";
            System.out.println(item.item().asString() + " " + state + ": " + new String(own, StandardCharsets.UTF_8).substring(0, Math.min(400, own.length)));
            if (other.failures().containsKey(item)) System.out.println("  failure: " + other.failures().get(item));
        }
    }
}
