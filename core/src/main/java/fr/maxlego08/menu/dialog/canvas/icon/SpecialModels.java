package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The geometry of the item models the client draws in code ({@code minecraft:special}), copied from its entity
 * models: chests, shulker boxes, shields, heads, banners, the conduit, the decorated pot and the copper golem
 * statue. Boxes are unwrapped on their texture as entity models are, and parts are posed as {@code ModelPart} poses
 * them.
 */
public final class SpecialModels {

    /**
     * The texture variable of a special model's faces.
     */
    public static final String TEXTURE = "#entity";
    private static final String OVERLAY = "#overlay";
    private static final String SIDE = "#side";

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
            case "conduit" -> Optional.of(new Special(conduit(), "minecraft:entity/conduit/base"));
            case "decorated_pot" -> Optional.of(new Special(decoratedPot(),
                    Map.of(TEXTURE.substring(1), "minecraft:entity/decorated_pot/decorated_pot_base", SIDE.substring(1), "minecraft:entity/decorated_pot/decorated_pot_side"),
                    List.of()));
            case "copper_golem_statue" -> copperGolemStatue(model);
            default -> Optional.empty();
        };
    }

    private static @NotNull Optional<Special> copperGolemStatue(@NotNull JsonObject model) {
        String pose = model.has("pose") ? model.get("pose").getAsString() : "standing";
        if (!pose.equals("standing")) return Optional.empty();
        String texture = "minecraft:entity/copper_golem/copper_golem";
        if (model.has("texture")) {
            var key = ModelLoader.key(model.get("texture").getAsString());
            String path = key.value();
            if (path.startsWith("textures/")) path = path.substring("textures/".length());
            if (path.endsWith(".png")) path = path.substring(0, path.length() - ".png".length());
            texture = key.namespace() + ":" + path;
        }
        return Optional.of(new Special(copperGolem(), texture));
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
            case "dragon" -> Optional.of(new Special(dragonHead(), "minecraft:entity/enderdragon/dragon"));
            case "piglin" -> Optional.of(new Special(piglinHead(), "minecraft:entity/piglin/piglin"));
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

    /**
     * The dragon head of {@code DragonHeadModel}, entity space (Y down), on a 256×256 texture: the head at three
     * quarters of its size, its scales and nostrils (mirrored on the left), and the jaw opened as the item shows it.
     */
    static @NotNull List<BlockModel.Quad> dragonHead() {
        List<BlockModel.Quad> head = new ArrayList<>();
        cube(head, 256, 256, 176, 44, -6, -1, -24, 12, 5, 16);
        cube(head, 256, 256, 112, 30, -8, -8, -10, 16, 16, 16);
        head.addAll(mirrored(256, 256, 0, 0, -5, -12, -4, 2, 4, 6));
        head.addAll(mirrored(256, 256, 112, 0, -5, -3, -22, 2, 2, 4));
        cube(head, 256, 256, 0, 0, 3, -12, -4, 2, 4, 6);
        cube(head, 256, 256, 112, 0, 3, -3, -22, 2, 2, 4);
        List<BlockModel.Quad> jaw = new ArrayList<>();
        cube(jaw, 256, 256, 176, 65, -6, 0, -16, 12, 4, 16);
        Transform headPose = pose(0, -7.986666 * 0.75, 0, 0, 0, 0, 0.75);
        List<BlockModel.Quad> quads = new ArrayList<>(posed(head, headPose));
        quads.addAll(posed(jaw, headPose.then(pose(0, 4, -8, 0.2, 0, 0, 1))));
        return List.copyOf(quads);
    }

    /**
     * The piglin head of {@code PiglinHeadModel}, entity space (Y down), on a 64×64 texture: the head, the snout,
     * the tusks and the ears, turned out as the item shows them.
     */
    static @NotNull List<BlockModel.Quad> piglinHead() {
        List<BlockModel.Quad> quads = new ArrayList<>();
        cube(quads, 64, 64, 0, 0, -5, -8, -4, 10, 8, 8);
        cube(quads, 64, 64, 31, 1, -2, -4, -5, 4, 4, 1);
        cube(quads, 64, 64, 2, 4, 2, -2, -5, 1, 2, 1);
        cube(quads, 64, 64, 2, 0, -3, -2, -5, 1, 2, 1);
        List<BlockModel.Quad> leftEar = new ArrayList<>();
        cube(leftEar, 64, 64, 51, 6, 0, 0, -2, 1, 5, 4);
        quads.addAll(posed(leftEar, pose(4.5, -6, 0, 0, 0, -0.7, 1)));
        List<BlockModel.Quad> rightEar = new ArrayList<>();
        cube(rightEar, 64, 64, 39, 6, -1, 0, -2, 1, 5, 4);
        quads.addAll(posed(rightEar, pose(-4.5, -6, 0, 0, 0, 0.7, 1)));
        return List.copyOf(quads);
    }

    /**
     * The shell of {@code ConduitRenderer}, entity space, on a 32×16 texture.
     */
    static @NotNull List<BlockModel.Quad> conduit() {
        List<BlockModel.Quad> quads = new ArrayList<>();
        cube(quads, 32, 16, 0, 0, -3, -3, -3, 6, 6, 6);
        return List.copyOf(quads);
    }

    /**
     * The decorated pot of {@code DecoratedPotRenderer}, block space (Y up, 0 to 16), without sherds: the neck, the
     * top and the bottom (their outer face only, as the client culls the other) on {@code decorated_pot_base}, and four sides on {@code decorated_pot_side}.
     */
    static @NotNull List<BlockModel.Quad> decoratedPot() {
        List<BlockModel.Quad> neck = new ArrayList<>();
        cube(neck, 32, 32, 0, 0, 4, 17, 4, 8, 3, 8, -0.1, TEXTURE, -1, false);
        cube(neck, 32, 32, 0, 5, 5, 20, 5, 6, 1, 6, 0.2, TEXTURE, -1, false);
        List<BlockModel.Quad> plane = new ArrayList<>();
        cube(plane, 32, 32, -14, 13, 0, 0, 0, 14, 0, 14);
        List<BlockModel.Quad> top = plane.stream().filter(quad -> quad.direction() == BlockModel.Direction.UP).toList();
        List<BlockModel.Quad> bottom = plane.stream().filter(quad -> quad.direction() == BlockModel.Direction.DOWN).toList();
        List<BlockModel.Quad> side = new ArrayList<>();
        cube(side, 16, 16, 1, 0, 0, 0, 0, 14, 16, 0, 0, SIDE, -1, false);
        side.removeIf(quad -> quad.direction() != BlockModel.Direction.NORTH);
        List<BlockModel.Quad> quads = new ArrayList<>(posed(neck, pose(0, 37, 16, Math.PI, 0, 0, 1)));
        quads.addAll(posed(top, pose(1, 16, 1, 0, 0, 0, 1)));
        quads.addAll(posed(bottom, pose(1, 0, 1, 0, 0, 0, 1)));
        quads.addAll(posed(side, pose(15, 16, 1, 0, 0, Math.PI, 1)));
        quads.addAll(posed(side, pose(1, 16, 1, 0, -Math.PI / 2, Math.PI, 1)));
        quads.addAll(posed(side, pose(15, 16, 15, 0, Math.PI / 2, Math.PI, 1)));
        quads.addAll(posed(side, pose(1, 16, 15, Math.PI, 0, 0, 1)));
        return List.copyOf(quads);
    }

    /**
     * The standing copper golem of {@code CopperGolemModel}, entity space (Y down), on a 64×64 texture, turned over
     * as {@code CopperGolemStatueModel} does.
     */
    static @NotNull List<BlockModel.Quad> copperGolem() {
        List<BlockModel.Quad> body = new ArrayList<>();
        cube(body, 64, 64, 0, 15, -4, -6, -3, 8, 6, 6);
        List<BlockModel.Quad> head = new ArrayList<>();
        cube(head, 64, 64, 0, 0, -4, -5, -5, 8, 5, 10, 0.015, TEXTURE, -1, false);
        cube(head, 64, 64, 56, 0, -1, -2, -6, 2, 3, 2);
        cube(head, 64, 64, 37, 8, -1, -9, -1, 2, 4, 2, -0.015, TEXTURE, -1, false);
        cube(head, 64, 64, 37, 0, -2, -13, -2, 4, 4, 4, -0.015, TEXTURE, -1, false);
        List<BlockModel.Quad> rightArm = new ArrayList<>();
        cube(rightArm, 64, 64, 36, 16, -3, -1, -2, 3, 10, 4);
        List<BlockModel.Quad> leftArm = new ArrayList<>();
        cube(leftArm, 64, 64, 50, 16, 0, -1, -2, 3, 10, 4);
        List<BlockModel.Quad> rightLeg = new ArrayList<>();
        cube(rightLeg, 64, 64, 0, 27, -4, 0, -2, 4, 5, 4);
        List<BlockModel.Quad> leftLeg = new ArrayList<>();
        cube(leftLeg, 64, 64, 16, 27, 0, 0, -2, 4, 5, 4);
        Transform root = pose(0, 0, 0, 0, 0, Math.PI, 1);
        Transform bodyPose = root.then(pose(0, -5, 0, 0, 0, 0, 1));
        List<BlockModel.Quad> quads = new ArrayList<>(posed(body, bodyPose));
        quads.addAll(posed(head, bodyPose.then(pose(0, -6, 0, 0, 0, 0, 1))));
        quads.addAll(posed(rightArm, bodyPose.then(pose(-4, -6, 0, 0, 0, 0, 1))));
        quads.addAll(posed(leftArm, bodyPose.then(pose(4, -6, 0, 0, 0, 0, 1))));
        quads.addAll(posed(rightLeg, root.then(pose(0, -5, 0, 0, 0, 0, 1))));
        quads.addAll(posed(leftLeg, root.then(pose(0, -5, 0, 0, 0, 0, 1))));
        return List.copyOf(quads);
    }

    /**
     * The pose of a part of an entity model, as {@code ModelPart#translateAndRotate} applies it: moved by its
     * offset, turned by its angles (Z, then Y, then X, in radians) and scaled.
     */
    static @NotNull Transform pose(double x, double y, double z, double xRot, double yRot, double zRot, double scale) {
        return Transform.translation(x, y, z)
                .then(Transform.rotation('z', Math.toDegrees(zRot)))
                .then(Transform.rotation('y', Math.toDegrees(yRot)))
                .then(Transform.rotation('x', Math.toDegrees(xRot)))
                .then(Transform.scale(scale, scale, scale));
    }

    /**
     * Moves faces by the pose of their part; each face keeps the direction nearest to its turned normal.
     */
    static @NotNull List<BlockModel.Quad> posed(@NotNull List<BlockModel.Quad> quads, @NotNull Transform pose) {
        List<BlockModel.Quad> moved = new ArrayList<>(quads.size());
        for (BlockModel.Quad quad : quads) {
            double[][] points = new double[quad.points().length][];
            for (int index = 0; index < points.length; index++) {
                double[] point = quad.points()[index];
                points[index] = pose.point(point[0], point[1], point[2]);
            }
            BlockModel.Direction direction = quad.direction();
            double[] normal = pose.normal(direction.x(), direction.y(), direction.z());
            moved.add(new BlockModel.Quad(points, quad.uvs(), nearest(normal), quad.texture(), quad.tintIndex(), quad.overlay()));
        }
        return moved;
    }

    private static @NotNull BlockModel.Direction nearest(double @NotNull [] normal) {
        BlockModel.Direction best = BlockModel.Direction.UP;
        double bestDot = Double.NEGATIVE_INFINITY;
        for (BlockModel.Direction direction : BlockModel.Direction.values()) {
            double dot = direction.x() * normal[0] + direction.y() * normal[1] + direction.z() * normal[2];
            if (dot > bestDot) {
                bestDot = dot;
                best = direction;
            }
        }
        return best;
    }

    /**
     * A box added with {@code mirror(true)}: the same box reflected across its middle along X, so each side shows
     * the texture of the opposite side, flipped.
     */
    static @NotNull List<BlockModel.Quad> mirrored(int textureWidth, int textureHeight, int u, int v,
                                                   double x, double y, double z, double width, double height, double depth) {
        List<BlockModel.Quad> quads = new ArrayList<>();
        cube(quads, textureWidth, textureHeight, u, v, x, y, z, width, height, depth);
        double sum = 2 * x + width;
        List<BlockModel.Quad> mirrored = new ArrayList<>(quads.size());
        for (BlockModel.Quad quad : quads) {
            int count = quad.points().length;
            double[][] points = new double[count][];
            double[][] uvs = new double[count][];
            for (int index = 0; index < count; index++) {
                double[] point = quad.points()[count - 1 - index];
                points[index] = new double[]{sum - point[0], point[1], point[2]};
                uvs[index] = quad.uvs()[count - 1 - index];
            }
            BlockModel.Direction direction = switch (quad.direction()) {
                case WEST -> BlockModel.Direction.EAST;
                case EAST -> BlockModel.Direction.WEST;
                default -> quad.direction();
            };
            mirrored.add(new BlockModel.Quad(points, uvs, direction, quad.texture(), quad.tintIndex(), quad.overlay()));
        }
        return mirrored;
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
