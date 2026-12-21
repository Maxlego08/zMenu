package fr.maxlego08.menu.dialog.canvas.icon;

import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Draws an item as the GUI does: an orthographic view, a depth buffer, nearest texture sampling and the GUI
 * lighting. A small software renderer: a face is two triangles.
 */
public final class IconRasterizer {

    private static final int ALPHA_CUTOFF = 26;
    private static final double[][] CORNERS = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
    private static final double[] FULL_UV = {0, 0, 16, 16};
    private static final double OVERLAY_DEPTH = 1e-4;

    private final int size;
    private final Function<Key, Optional<BufferedImage>> textures;

    /**
     * @param size     The width and height of the icon in pixels; a GUI item is 16.
     * @param textures Reads a texture, such as {@code minecraft:block/stone.png}.
     */
    public IconRasterizer(int size, @NotNull Function<Key, Optional<BufferedImage>> textures) {
        this.size = size;
        this.textures = textures;
    }

    /**
     * @param layers  The models of the item.
     * @param missing Called with each texture that cannot be read; its faces are left out.
     * @return The icon, transparent where nothing is drawn.
     */
    public @NotNull BufferedImage draw(@NotNull List<ItemModelResolver.Layer> layers, @NotNull Consumer<String> missing) {
        BufferedImage image = new BufferedImage(this.size, this.size, BufferedImage.TYPE_INT_ARGB);
        double[] depth = new double[this.size * this.size];
        Arrays.fill(depth, Double.NEGATIVE_INFINITY);
        Map<String, Optional<BufferedImage>> cache = new HashMap<>();
        for (ItemModelResolver.Layer layer : layers) {
            Transform view = layer.view();
            BlockModel model = layer.model();
            for (BlockModel.Element element : model.elements()) {
                Transform place = element.rotation() == null ? view : view.then(element.rotation().transform());
                for (var entry : element.faces().entrySet()) {
                    BlockModel.Direction direction = entry.getKey();
                    BlockModel.Face face = entry.getValue();
                    String reference = model.texture(face.texture());
                    if (reference == null) {
                        missing.accept(face.texture());
                        continue;
                    }
                    Optional<BufferedImage> texture = cache.computeIfAbsent(reference, this::texture);
                    if (texture.isEmpty()) {
                        missing.accept(reference);
                        continue;
                    }
                    double[] normal = place.normal(direction.x(), direction.y(), direction.z());
                    double light = GuiLighting.brightness(model.guiLight(), element.shade(), normal);
                    double[] uv = face.uv() != null ? face.uv() : defaultUv(direction, element.from(), element.to());
                    double[][] screen = new double[4][];
                    for (int corner = 0; corner < 4; corner++) {
                        double[] point = corner(direction, element.from(), element.to(), CORNERS[corner][0], CORNERS[corner][1]);
                        double[] moved = place.point(point[0], point[1], point[2]);
                        screen[corner] = new double[]{this.size / 2.0 + moved[0] * this.size, this.size / 2.0 - moved[1] * this.size, moved[2]};
                    }
                    Surface surface = new Surface(texture.get(), uv, face.rotation(), layer.tint(face.tintIndex()), light, false);
                    this.triangle(screen[0], screen[1], screen[2], CORNERS[0], CORNERS[1], CORNERS[2], surface, image, depth);
                    this.triangle(screen[0], screen[2], screen[3], CORNERS[0], CORNERS[2], CORNERS[3], surface, image, depth);
                }
            }
            for (BlockModel.Quad quad : model.quads()) {
                String reference = model.texture(quad.texture());
                Optional<BufferedImage> texture = reference == null ? Optional.empty() : cache.computeIfAbsent(reference, this::texture);
                if (texture.isEmpty()) {
                    missing.accept(reference == null ? quad.texture() : reference);
                    continue;
                }
                BlockModel.Direction direction = quad.direction();
                double light = GuiLighting.brightness(model.guiLight(), true, view.normal(direction.x(), direction.y(), direction.z()));
                double[][] screen = new double[4][];
                double[][] corners = new double[4][];
                for (int corner = 0; corner < 4; corner++) {
                    double[] point = quad.points()[corner];
                    double[] moved = view.point(point[0], point[1], point[2]);
                    screen[corner] = new double[]{this.size / 2.0 + moved[0] * this.size, this.size / 2.0 - moved[1] * this.size, moved[2]};
                    corners[corner] = new double[]{quad.uvs()[corner][0] / 16, quad.uvs()[corner][1] / 16};
                }
                Surface surface = new Surface(texture.get(), FULL_UV, 0, layer.tint(quad.tintIndex()), light, quad.overlay());
                this.triangle(screen[0], screen[1], screen[2], corners[0], corners[1], corners[2], surface, image, depth);
                this.triangle(screen[0], screen[2], screen[3], corners[0], corners[2], corners[3], surface, image, depth);
            }
        }
        return image;
    }

    private @NotNull Optional<BufferedImage> texture(@NotNull String reference) {
        Key key = ModelLoader.key(reference);
        Optional<BufferedImage> image = this.textures.apply(Key.key(key.namespace(), key.value() + ".png"));
        return image.map(value -> value.getHeight() > value.getWidth() ? value.getSubimage(0, 0, value.getWidth(), value.getWidth()) : value);
    }

    /**
     * @param overlay True to draw over what is already at the same depth.
     */
    private record Surface(@NotNull BufferedImage texture, double @NotNull [] uv, int rotation, int tint, double light, boolean overlay) {
    }

    /**
     * The texture area of a face without {@code uv}: the part of the block the face covers.
     */
    static double @NotNull [] defaultUv(@NotNull BlockModel.Direction direction, double @NotNull [] f, double @NotNull [] t) {
        return switch (direction) {
            case DOWN -> new double[]{f[0], 16 - t[2], t[0], 16 - f[2]};
            case UP -> new double[]{f[0], f[2], t[0], t[2]};
            case NORTH -> new double[]{16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]};
            case SOUTH -> new double[]{f[0], 16 - t[1], t[0], 16 - f[1]};
            case WEST -> new double[]{f[2], 16 - t[1], t[2], 16 - f[1]};
            case EAST -> new double[]{16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]};
        };
    }

    /**
     * A point of a face: {@code a} runs along the texture's U, {@code b} along its V, both 0 to 1.
     */
    static double @NotNull [] corner(@NotNull BlockModel.Direction direction, double @NotNull [] f, double @NotNull [] t, double a, double b) {
        double dx = t[0] - f[0];
        double dy = t[1] - f[1];
        double dz = t[2] - f[2];
        return switch (direction) {
            case NORTH -> new double[]{t[0] - a * dx, t[1] - b * dy, f[2]};
            case SOUTH -> new double[]{f[0] + a * dx, t[1] - b * dy, t[2]};
            case WEST -> new double[]{f[0], t[1] - b * dy, f[2] + a * dz};
            case EAST -> new double[]{t[0], t[1] - b * dy, t[2] - a * dz};
            case UP -> new double[]{f[0] + a * dx, t[1], f[2] + b * dz};
            case DOWN -> new double[]{f[0] + a * dx, f[1], t[2] - b * dz};
        };
    }

    private void triangle(double[] p0, double[] p1, double[] p2, double[] a0, double[] a1, double[] a2,
                          @NotNull Surface surface, @NotNull BufferedImage image, double @NotNull [] depth) {
        double area = (p1[0] - p0[0]) * (p2[1] - p0[1]) - (p2[0] - p0[0]) * (p1[1] - p0[1]);
        if (Math.abs(area) < 1e-9) return;
        int minX = (int) Math.max(0, Math.floor(Math.min(p0[0], Math.min(p1[0], p2[0]))));
        int maxX = (int) Math.min(this.size - 1, Math.ceil(Math.max(p0[0], Math.max(p1[0], p2[0]))));
        int minY = (int) Math.max(0, Math.floor(Math.min(p0[1], Math.min(p1[1], p2[1]))));
        int maxY = (int) Math.min(this.size - 1, Math.ceil(Math.max(p0[1], Math.max(p1[1], p2[1]))));
        BufferedImage texture = surface.texture();
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                double px = x + 0.5;
                double py = y + 0.5;
                double w0 = ((p1[0] - px) * (p2[1] - py) - (p2[0] - px) * (p1[1] - py)) / area;
                double w1 = ((p2[0] - px) * (p0[1] - py) - (p0[0] - px) * (p2[1] - py)) / area;
                double w2 = 1 - w0 - w1;
                if (w0 < -1e-6 || w1 < -1e-6 || w2 < -1e-6) continue;
                double z = w0 * p0[2] + w1 * p1[2] + w2 * p2[2];
                int index = y * this.size + x;
                if (surface.overlay() ? z < depth[index] - OVERLAY_DEPTH : z <= depth[index]) continue;
                double a = w0 * a0[0] + w1 * a1[0] + w2 * a2[0];
                double b = w0 * a0[1] + w1 * a1[1] + w2 * a2[1];
                for (int turn = 0; turn < surface.rotation() / 90; turn++) {
                    double turned = 1 - b;
                    b = a;
                    a = turned;
                }
                double[] uv = surface.uv();
                double u = uv[0] + (uv[2] - uv[0]) * a;
                double v = uv[1] + (uv[3] - uv[1]) * b;
                int tx = (int) Math.min(texture.getWidth() - 1, Math.max(0, Math.floor(u / 16 * texture.getWidth())));
                int ty = (int) Math.min(texture.getHeight() - 1, Math.max(0, Math.floor(v / 16 * texture.getHeight())));
                int argb = texture.getRGB(tx, ty);
                if ((argb >>> 24) < ALPHA_CUTOFF) continue;
                int tint = surface.tint();
                double light = surface.light();
                int red = (int) Math.round(((argb >> 16) & 255) * light * ((tint >> 16) & 255) / 255.0);
                int green = (int) Math.round(((argb >> 8) & 255) * light * ((tint >> 8) & 255) / 255.0);
                int blue = (int) Math.round((argb & 255) * light * (tint & 255) / 255.0);
                depth[index] = z;
                image.setRGB(x, y, 0xFF000000 | (red << 16) | (green << 8) | blue);
            }
        }
    }
}
