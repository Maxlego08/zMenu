package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The geometry of the item models the client draws in code ({@code minecraft:special}), copied from its entity
 * models: chests, shulker boxes and shields. Boxes are unwrapped on their texture as entity models are.
 */
public final class SpecialModels {

    /**
     * The texture variable of a special model's faces.
     */
    public static final String TEXTURE = "#entity";

    private SpecialModels() {
    }

    /**
     * A special model: its faces and the texture they use.
     *
     * @param quads   The faces, in model units.
     * @param texture The texture, such as {@code minecraft:entity/chest/normal}.
     */
    public record Special(@NotNull List<BlockModel.Quad> quads, @NotNull String texture) {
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
            default -> Optional.empty();
        };
    }

    private static @NotNull String textureName(@NotNull JsonObject model, @NotNull String fallback) {
        return model.has("texture") ? ModelLoader.key(model.get("texture").getAsString()).value() : fallback;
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
     * Adds the six faces of a box of an entity model, unwrapped from {@code (u, v)} like the client's
     * {@code ModelPart.Cube}.
     */
    static void cube(@NotNull List<BlockModel.Quad> quads, int textureWidth, int textureHeight, int u, int v,
                     double x, double y, double z, double width, double height, double depth) {
        double x2 = x + width;
        double y2 = y + height;
        double z2 = z + depth;
        double[] p0 = {x, y, z};
        double[] p1 = {x2, y, z};
        double[] p2 = {x2, y2, z};
        double[] p3 = {x, y2, z};
        double[] p4 = {x, y, z2};
        double[] p5 = {x2, y, z2};
        double[] p6 = {x2, y2, z2};
        double[] p7 = {x, y2, z2};
        double u0 = u;
        double u1 = u + depth;
        double u2 = u + depth + width;
        double u3 = u + depth + width + width;
        double u4 = u + depth + width + depth;
        double u5 = u + depth + width + depth + width;
        double v0 = v;
        double v1 = v + depth;
        double v2 = v + depth + height;
        double su = 16.0 / textureWidth;
        double sv = 16.0 / textureHeight;
        quads.add(polygon(new double[][]{p5, p4, p0, p1}, u1, v0, u2, v1, su, sv, BlockModel.Direction.DOWN));
        quads.add(polygon(new double[][]{p2, p3, p7, p6}, u2, v1, u3, v0, su, sv, BlockModel.Direction.UP));
        quads.add(polygon(new double[][]{p0, p4, p7, p3}, u0, v1, u1, v2, su, sv, BlockModel.Direction.WEST));
        quads.add(polygon(new double[][]{p1, p0, p3, p2}, u1, v1, u2, v2, su, sv, BlockModel.Direction.NORTH));
        quads.add(polygon(new double[][]{p5, p1, p2, p6}, u2, v1, u4, v2, su, sv, BlockModel.Direction.EAST));
        quads.add(polygon(new double[][]{p4, p5, p6, p7}, u4, v1, u5, v2, su, sv, BlockModel.Direction.SOUTH));
    }

    private static @NotNull BlockModel.Quad polygon(double @NotNull [] @NotNull [] points, double ua, double va, double ub, double vb,
                                                    double su, double sv, @NotNull BlockModel.Direction direction) {
        double[][] uvs = {{ub * su, va * sv}, {ua * su, va * sv}, {ua * su, vb * sv}, {ub * su, vb * sv}};
        return new BlockModel.Quad(points, uvs, direction, TEXTURE);
    }
}
