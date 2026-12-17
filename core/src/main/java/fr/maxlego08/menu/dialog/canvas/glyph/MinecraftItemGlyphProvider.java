package fr.maxlego08.menu.dialog.canvas.glyph;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.dialog.canvas.GlyphCell;
import fr.maxlego08.menu.api.dialog.canvas.GlyphProvider;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import fr.maxlego08.menu.common.canvas.TextureMetrics;
import fr.maxlego08.menu.dialog.canvas.icon.IconFingerprint;
import fr.maxlego08.menu.dialog.canvas.icon.IconRasterizer;
import fr.maxlego08.menu.dialog.canvas.icon.ItemModelResolver;
import fr.maxlego08.menu.dialog.canvas.icon.ModelData;
import fr.maxlego08.menu.dialog.canvas.icon.ModelLoader;
import fr.maxlego08.menu.dialog.canvas.vanilla.VanillaAssets;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * Item icons as the inventory draws them, baked from the client's item models: {@code minecraft-item:<id>},
 * such as {@code minecraft-item:grass_block} or {@code minecraft-item:minecraft:red_bed}. The item's
 * {@code custom_model_data} can follow in brackets ({@link ModelData}): {@code minecraft-item:stick[cmd=10000]} is
 * the stick of an ItemsAdder item.
 * <p>
 * An icon is drawn at 4 times its size, 64×64, and shown 16 pixels high. An item that is not baked gets its flat
 * texture, {@code minecraft:item/<id>} then {@code minecraft:block/<id>}: the items drawn by code that
 * {@code SpecialModels} does not draw (pots with sherds, statues in other poses), and every item when
 * {@code dialog-canvas.item-icons} is {@code texture}.
 */
public final class MinecraftItemGlyphProvider implements GlyphProvider {

    /**
     * The prefix of the glyph references of this provider.
     */
    public static final String PREFIX = "minecraft-item";
    private static final int SCALE = 4;
    private static final int ICON_HEIGHT = 16;

    private final VanillaAssets assets;
    private final MinecraftGlyphProvider textures;
    private final Map<String, Optional<ResolvedGlyph>> glyphs = new ConcurrentHashMap<>();
    private final Map<Key, BufferedImage> images = new ConcurrentHashMap<>();
    private final Map<String, Baked> baked = new ConcurrentHashMap<>();
    private final BooleanSupplier bake;
    private volatile ItemModelResolver resolver;

    /**
     * @param assets The client of the server's version.
     * @param bake   True to bake the icons from their models, false to draw their flat textures.
     */
    public MinecraftItemGlyphProvider(@NotNull VanillaAssets assets, @NotNull BooleanSupplier bake) {
        this.assets = assets;
        this.bake = bake;
        this.textures = new MinecraftGlyphProvider(assets);
    }

    /**
     * @param item The item, such as {@code grass_block}.
     * @return Its glyph reference.
     */
    public static @NotNull String reference(@NotNull String item) {
        return PREFIX + ":" + item;
    }

    @Override
    public @NotNull Key key() {
        return ZMenuKeys.parse(PREFIX);
    }

    @Override
    public boolean isAvailable() {
        return this.assets.isReady();
    }

    @Override
    public @NotNull Optional<ResolvedGlyph> resolve(@NotNull String path) {
        if (!this.assets.isReady()) return Optional.empty();
        return this.glyphs.computeIfAbsent(path, this::bake);
    }

    private @NotNull Optional<ResolvedGlyph> bake(@NotNull String path) {
        Optional<ModelData.Parsed> parsed = ModelData.parse(path);
        if (parsed.isEmpty()) return Optional.empty();
        ModelData data = parsed.get().data();
        Key item;
        try {
            item = ModelLoader.key(parsed.get().item());
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
        if (!this.bake.getAsBoolean()) return this.texture(path, item);
        Optional<ItemModelResolver.ResolvedItem> resolved = this.resolver().resolve(item, data);
        if (resolved.isEmpty() || !resolved.get().complete()) return this.texture(path, item);
        String fingerprint = IconFingerprint.of(resolved.get().layers(), this.assets);
        Baked cached = this.baked.get(path);
        if (cached != null && cached.fingerprint().equals(fingerprint)) {
            if (cached.glyph().isEmpty()) return this.texture(path, item);
            this.images.put(cached.texture(), cached.image());
            return cached.glyph();
        }
        IconRasterizer rasterizer = new IconRasterizer(ICON_HEIGHT * SCALE, this.assets::texture);
        BufferedImage image = rasterizer.draw(resolved.get().layers(), missing -> {
        });
        int size = image.getWidth();
        int ink = TextureMetrics.inkWidth(image, 0, 0, size, size);
        Key texture = Key.key(ZMenuKeys.NAMESPACE, "font/canvas/item/" + item.namespace() + "/" + item.value() + dataFolder(data) + ".png");
        if (ink <= 0) {
            this.baked.put(path, new Baked(fingerprint, Optional.empty(), texture, image));
            return this.texture(path, item);
        }
        this.images.put(texture, image);
        GlyphCell cell = new GlyphCell(texture, 1, 1, 0, 0, size, size, ICON_HEIGHT, ink, null, null, 0);
        Optional<ResolvedGlyph> glyph = Optional.of(new ResolvedGlyph(reference(path), List.of(cell), false));
        this.baked.put(path, new Baked(fingerprint, glyph, texture, image));
        return glyph;
    }

    /**
     * @return Where the icons of an item with this data are kept apart: {@code /cmd_10000} for one whole float,
     * else {@code /data_<hash>}.
     */
    static @NotNull String dataFolder(@NotNull ModelData data) {
        if (data.isEmpty()) return "";
        String suffix = data.suffix();
        if (suffix.matches("\\[cmd=-?\\d+]")) return "/cmd_" + suffix.substring(5, suffix.length() - 1);
        return "/data_" + Integer.toHexString(suffix.hashCode());
    }

    /**
     * An icon baked in an earlier generation, kept while the files it is drawn from do not change.
     *
     * @param fingerprint The {@link IconFingerprint} of its layers.
     * @param glyph       Its glyph, or an empty result when it draws nothing.
     * @param texture     The texture of the pack it is written to.
     * @param image       The icon.
     */
    private record Baked(@NotNull String fingerprint, @NotNull Optional<ResolvedGlyph> glyph, @NotNull Key texture, @NotNull BufferedImage image) {
    }

    /**
     * The flat texture of an item that cannot be baked: {@code minecraft:item/<id>}, then
     * {@code minecraft:block/<id>}.
     */
    private @NotNull Optional<ResolvedGlyph> texture(@NotNull String path, @NotNull Key item) {
        if (!item.namespace().equals(Key.MINECRAFT_NAMESPACE)) return Optional.empty();
        for (String folder : new String[]{"item/", "block/"}) {
            Optional<ResolvedGlyph> glyph = this.textures.resolve(folder + item.value());
            if (glyph.isPresent()) {
                ResolvedGlyph icon = new ResolvedGlyph(reference(path), glyph.get().cells(), glyph.get().animated());
                return Optional.of(icon.height() == ICON_HEIGHT ? icon : icon.withHeight(ICON_HEIGHT));
            }
        }
        return Optional.empty();
    }

    private @NotNull ItemModelResolver resolver() {
        ItemModelResolver current = this.resolver;
        if (current == null) {
            current = new ItemModelResolver(this.assets, new ModelLoader(this.assets));
            this.resolver = current;
        }
        return current;
    }

    @Override
    public @NotNull Optional<BufferedImage> readTexture(@NotNull Key texture) {
        BufferedImage image = this.images.get(texture);
        return image != null ? Optional.of(image) : this.assets.texture(texture);
    }

    /**
     * Forgets the glyphs and models of the last generation. The baked icons are kept: the next generation
     * draws again only the items whose {@link IconFingerprint} changed.
     */
    @Override
    public void reload() {
        this.glyphs.clear();
        this.images.clear();
        this.resolver = null;
    }
}
