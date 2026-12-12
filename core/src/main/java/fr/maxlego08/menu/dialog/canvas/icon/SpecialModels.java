package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The geometry of the item models the client draws in code ({@code minecraft:special}), copied from its entity
 * models: chests, shulker boxes, shields, heads and banners. Boxes are unwrapped on their texture as entity
 * models are.
 */
public final class SpecialModels {

    /**
     * The texture variable of a special model's faces.
     */
    public static final String TEXTURE = "#entity";
    private static final String OVERLAY = "#overlay";

    private static final Map<String, Integer> DYE_COLORS = Map.ofEntries(
            Map.entry("white", 0xF9FFFE), Map.entry("orange", 0xF9801D), Map.entry("magenta", 0xC74EBD),
            Map.entry("light_blue", 0x3AB3DA), Map.entry("yellow", 0xFED83D), Map.entry("lime", 0x80C71F),
            Map.entry("pink", 0xF38BAA), Map.entry("gray", 0x474F52), Map.entry("light_gray", 0x9D9D97),
            Map.entry("cyan", 0x169C9C), Map.entry("purple", 0x8932B8), Map.entry("blue", 0x3C44AA),
            Map.entry("brown", 0x835432), Map.entry("green", 0x5E7C16), Map.entry("red", 0xB02E26),
            Map.entry("black", 0x1D1D21));

    private SpecialModels() {
    }

    /**
     * A special model: its faces, the textures of their variables and the tints of their tint indexes.
     *
     * @param quads    The faces, in model units.
     * @param textures The texture of each variable (without {@code #}), such as {@code minecraft:entity/chest/normal}.
     * @param tints    The tint of each tint index, as {@code 0xRRGGBB}.
     */
    public record Special(@NotNull List<BlockModel.Quad> quads, @NotNull Map<String, String> textures, @NotNull List<Integer> tints) {

        Special(@NotNull List<BlockModel.Quad> quads, @NotNull String texture) {
            this(quads, Map.of(TEXTURE.substring(1), texture), List.of());
        }
    }

    /**
     * @param model The {@code model} of a {@code minecraft:special} item model.
     * @return Its geometry, or an empty result for a kind zMenu does not draw.
     */
    public static @NotNull Optional<Special> of(@NotNull JsonObject model) {
        if (!model.has("type")) return Optional.empty();
        String type = ModelLoader.key(model.get("type").getAsString()).value();
        return switch (type) {
            case "chest" -> Optional.of(new Special(chest(), "minecraft:entity/chest/" + textureName(model, "normal")));
            case "shulker_box" -> Optional.of(new Special(shulkerBox(), "minecraft:entity/shulker/" + textureName(model, "shulker")));
            case "shield" -> Optional.of(new Special(shield(), "minecraft:entity/shield/shield_base_nopattern"));
            case "head" -> head(model.has("kind") ? model.get("kind").getAsString() : "");
            case "player_head" -> Optional.of(new Special(head(true), "minecraft:entity/player/wide/steve"));
            case "banner" -> banner(model.has("color") ? model.get("color").getAsString() : "white");
            default -> Optional.empty();
        };
    }

    private static @NotNull String textureName(@NotNull JsonObject model, @NotNull String fallback) {
        return model.has("texture") ? ModelLoader.key(model.get("texture").getAsString()).value() : fallback;
    }

    private static @NotNull Optional<Special> head(@NotNull String kind) {
        return switch (kind) {
            case "skeleton" -> Optional.of(new Special(head(false), "minecraft:entity/skeleton/skeleton"));
            case "wither_skeleton" -> Optional.of(new Special(head(false), "minecraft:entity/skeleton/wither_skeleton"));
            case "creeper" -> Optional.of(new Special(head(false), "minecraft:entity/creeper/creeper"));
            case "zombie" -> Optional.of(new Special(head(true), "minecraft:entity/zombie/zombie"));
            default -> Optional.empty();
        };
    }

    private static @NotNull Optional<Special> banner(@NotNull String color) {
        Integer tint = DYE_COLORS.get(color);
        if (tint == null) return Optional.empty();
        return Optional.of(new Special(banner(),
                Map.of(TEXTURE.substring(1), "minecraft:entity/banner/banner_base", OVERLAY.substring(1), "minecraft:entity/banner/base"),
                List.of(tint)));
    }

    /**
     * The chest of {@code ChestModel}: a body, a lid and a lock, Y up, 0 to 16.
     */
    static @NotNull List<BlockModel.Quad> chest() {
        List<BlockModel.Quad> quads = new ArrayList<>();
        cube(quads, 64, 64, 0, 19, 1, 0, 1, 14, 10, 14);
        cube(quads, 64, 64, 0, 0, 1, 9, 1, 14, 5, 14);
        cube(quads, 64, 64, 0, 0, 7, 7, 15, 2, 4, 1);
        return List.copyOf(quads);
    }

    /**
     * The closed shulker box of {@code ShulkerModel}: a base and a lid, entity space (Y down); the item's
     * transformation turns it over into the block.
     */
    static @NotNull List<BlockModel.Quad> shulkerBox() {
        List<BlockModel.Quad> quads = new ArrayList<>();
        cube(quads, 64, 64, 0, 28, -8, 16, -8, 16, 8, 16);
        cube(quads, 64, 64, 0, 0, -8, 8, -8, 16, 12, 16);
        return List.copyOf(quads);
    }

    /**
     * The shield of {@code ShieldModel}: a plate and a handle, entity space (Y down).
     */
    static @NotNull List<BlockModel.Quad> shield() {
        List<BlockModel.Quad> quads = new ArrayList<>();
        cube(quads, 64, 64, 0, 0, -6, -11, -2, 12, 22, 1);
        cube(quads, 64, 64, 26, 0, -1, -3, -1, 2, 6, 6);
        return List.copyOf(quads);
    }

    /**
     * The head of {@code SkullModel}, entity space (Y down): a mob head on a 64×32 texture, or a humanoid head
     * on a 64×64 texture with its hat layer, 0.25 larger.
     */
    static @NotNull List<BlockModel.Quad> head(boolean humanoid) {
        List<BlockModel.Quad> quads = new ArrayList<>();
        int height = humanoid ? 64 : 32;
        cube(quads, 64, height, 0, 0, -4, -8, -4, 8, 8, 8, 0, TEXTURE, -1, false);
        if (humanoid) cube(quads, 64, height, 32, 0, -4, -8, -4, 8, 8, 8, 0.25, TEXTURE, -1, false);
        return List.copyOf(quads);
    }

    /**
     * The standing banner of {@code BannerModel} and {@code BannerFlagModel}, entity space (Y down): the pole,
     * the bar and the flag on {@code banner/banner_base}, then the flag again on the base pattern, tinted with its color.
     */
    static @NotNull List<BlockModel.Quad> banner() {
        List<BlockModel.Quad> quads = new ArrayList<>();
        cube(quads, 64, 64, 44, 0, -1, -42, -1, 2, 42, 2);
        cube(quads, 64, 64, 0, 42, -10, -44, -1, 20, 2, 2);
        cube(quads, 64, 64, 0, 0, -10, -44, -2, 20, 40, 1);
        cube(quads, 64, 64, 0, 0, -10, -44, -2, 20, 40, 1, 0, OVERLAY, 0, true);
        return List.copyOf(quads);
    }

    static void cube(@NotNull List<BlockModel.Quad> quads, int textureWidth, int textureHeight, int u, int v,
                     double x, double y, double z, double width, double height, double depth) {
        cube(quads, textureWidth, textureHeight, u, v, x, y, z, width, height, depth, 0, TEXTURE, -1, false);
    }

    /**
     * Adds the six faces of a box of an entity model, unwrapped from {@code (u, v)} like the client's
     * {@code ModelPart.Cube}; {@code grow} makes it larger on every side without changing its texture area.
     */
    static void cube(@NotNull List<BlockModel.Quad> quads, int textureWidth, int textureHeight, int u, int v,
                     double x, double y, double z, double width, double height, double depth, double grow,
                     @NotNull String texture, int tintIndex, boolean overlay) {
        double x1 = x - grow;
        double y1 = y - grow;
        double z1 = z - grow;
        double x2 = x + width + grow;
        double y2 = y + height + grow;
        double z2 = z + depth + grow;
        double[] p0 = {x1, y1, z1};
        double[] p1 = {x2, y1, z1};
        double[] p2 = {x2, y2, z1};
        double[] p3 = {x1, y2, z1};
        double[] p4 = {x1, y1, z2};
        double[] p5 = {x2, y1, z2};
        double[] p6 = {x2, y2, z2};
        double[] p7 = {x1, y2, z2};
        double u0 = u;
        double u1 = u + depth;
        double u2 = u + depth + width;
        double u3 = u + depth + width + width;
        double u4 = u + depth + width + depth;
        double u5 = u + depth + width + depth + width;
        double v0 = v;
        double v1 = v + depth;
        double v2 = v + depth + height;
        Face face = new Face(16.0 / textureWidth, 16.0 / textureHeight, texture, tintIndex, overlay);
        quads.add(face.polygon(new double[][]{p5, p4, p0, p1}, u1, v0, u2, v1, BlockModel.Direction.DOWN));
        quads.add(face.polygon(new double[][]{p2, p3, p7, p6}, u2, v1, u3, v0, BlockModel.Direction.UP));
        quads.add(face.polygon(new double[][]{p0, p4, p7, p3}, u0, v1, u1, v2, BlockModel.Direction.WEST));
        quads.add(face.polygon(new double[][]{p1, p0, p3, p2}, u1, v1, u2, v2, BlockModel.Direction.NORTH));
        quads.add(face.polygon(new double[][]{p5, p1, p2, p6}, u2, v1, u4, v2, BlockModel.Direction.EAST));
        quads.add(face.polygon(new double[][]{p4, p5, p6, p7}, u4, v1, u5, v2, BlockModel.Direction.SOUTH));
    }

    private record Face(double su, double sv, @NotNull String texture, int tintIndex, boolean overlay) {

        @NotNull BlockModel.Quad polygon(double @NotNull [] @NotNull [] points, double ua, double va, double ub, double vb,
                                         @NotNull BlockModel.Direction direction) {
            double[][] uvs = {{ub * this.su, va * this.sv}, {ua * this.su, va * this.sv}, {ua * this.su, vb * this.sv}, {ub * this.su, vb * this.sv}};
            return new BlockModel.Quad(points, uvs, direction, this.texture, this.tintIndex, this.overlay);
        }
    }
}
