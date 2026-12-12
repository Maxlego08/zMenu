package fr.maxlego08.menu.dialog.canvas.icon;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * A block or item model with its parents resolved: what a GUI icon is drawn from.
 *
 * @param textures  The texture variables, such as {@code side → minecraft:block/dirt}, references to other
 *                  variables already followed where they lead somewhere.
 * @param elements  The cuboids. For a {@code builtin/generated} model, one flat element per layer.
 * @param gui       The {@code display.gui} transform, in model units (translation in 1/16 block).
 * @param guiLight  How the GUI lights the model.
 * @param generated True for a flat item model made of layers ({@code item/generated}).
 * @param quads     Faces given point by point, as entity models are: the special models drawn by code.
 */
public record BlockModel(@NotNull Map<String, String> textures, @NotNull List<Element> elements, @NotNull Display gui,
                         @NotNull GuiLight guiLight, boolean generated, @NotNull List<Quad> quads) {

    /**
     * A model without point-by-point faces.
     */
    public BlockModel(@NotNull Map<String, String> textures, @NotNull List<Element> elements, @NotNull Display gui,
                      @NotNull GuiLight guiLight, boolean generated) {
        this(textures, elements, gui, guiLight, generated, List.of());
    }

    /**
     * A face given point by point.
     *
     * @param points    The four corners in model units (0 to 16 for a block), in order around the face.
     * @param uvs       The texture coordinates of each corner, 0 to 16 across the whole texture.
     * @param direction The direction the face looks to, for its light.
     * @param texture   The texture variable or texture.
     * @param tintIndex The tint of the layer it uses, -1 for none.
     * @param overlay   True for a face drawn over another one at the same place, such as a banner's color.
     */
    public record Quad(double @NotNull [] @NotNull [] points, double @NotNull [] @NotNull [] uvs, @NotNull Direction direction,
                       @NotNull String texture, int tintIndex, boolean overlay) {

        public Quad(double @NotNull [] @NotNull [] points, double @NotNull [] @NotNull [] uvs, @NotNull Direction direction, @NotNull String texture) {
            this(points, uvs, direction, texture, -1, false);
        }
    }

    /**
     * @param name A texture variable ({@code #side} or {@code side}) or a texture.
     * @return The texture it leads to, such as {@code minecraft:block/dirt}, or null if it leads nowhere.
     */
    public @Nullable String texture(@NotNull String name) {
        String current = name;
        for (int guard = 0; guard < 32; guard++) {
            if (!current.startsWith("#")) return current;
            String next = this.textures.get(current.substring(1));
            if (next == null) return null;
            current = next;
        }
        return null;
    }

    /**
     * How the GUI lights a model.
     */
    public enum GuiLight {
        /**
         * Lit from the side, as a block.
         */
        SIDE,
        /**
         * Lit from the front, as a flat item.
         */
        FRONT
    }

    /**
     * The six faces of a cuboid.
     */
    public enum Direction {
        DOWN(0, -1, 0), UP(0, 1, 0), NORTH(0, 0, -1), SOUTH(0, 0, 1), WEST(-1, 0, 0), EAST(1, 0, 0);

        private final int x;
        private final int y;
        private final int z;

        Direction(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        /**
         * @param name The name in a model, such as {@code north}.
         * @return The direction, or null.
         */
        public static @Nullable Direction byName(@NotNull String name) {
            for (Direction direction : values()) if (direction.name().equalsIgnoreCase(name)) return direction;
            return null;
        }

        /**
         * @return The X of the outward normal.
         */
        public int x() {
            return this.x;
        }

        /**
         * @return The Y of the outward normal.
         */
        public int y() {
            return this.y;
        }

        /**
         * @return The Z of the outward normal.
         */
        public int z() {
            return this.z;
        }
    }

    /**
     * A {@code display} entry.
     *
     * @param rotation    The rotation in degrees around X, then Y, then Z.
     * @param translation The translation in 1/16 block.
     * @param scale       The scale.
     */
    public record Display(double @NotNull [] rotation, double @NotNull [] translation, double @NotNull [] scale) {

        /**
         * The display of a model without one.
         */
        public static final Display NONE = new Display(new double[]{0, 0, 0}, new double[]{0, 0, 0}, new double[]{1, 1, 1});

        /**
         * The transform the client applies to a model in the GUI, from block units (0 to 1) to the GUI's view
         * of an item centred on the origin: centre, scale, rotate X·Y·Z, translate.
         *
         * @return The transform.
         */
        public @NotNull Transform transform() {
            return Transform.translation(this.translation[0] / 16, this.translation[1] / 16, this.translation[2] / 16)
                    .then(Transform.rotation('x', this.rotation[0]))
                    .then(Transform.rotation('y', this.rotation[1]))
                    .then(Transform.rotation('z', this.rotation[2]))
                    .then(Transform.scale(this.scale[0], this.scale[1], this.scale[2]))
                    .then(Transform.translation(-0.5, -0.5, -0.5));
        }
    }

    /**
     * A cuboid.
     *
     * @param from     The lowest corner, 0 to 16.
     * @param to       The highest corner.
     * @param rotation The rotation, or null.
     * @param shade    False when the element ignores directional lighting.
     * @param faces    The drawn faces.
     */
    public record Element(double @NotNull [] from, double @NotNull [] to, @Nullable ElementRotation rotation, boolean shade,
                          @NotNull Map<Direction, Face> faces) {
    }

    /**
     * The rotation of an element.
     *
     * @param origin  The point it turns around, 0 to 16.
     * @param axis    {@code x}, {@code y} or {@code z}.
     * @param angle   The angle in degrees.
     * @param rescale True to stretch the faces back to the block's size.
     */
    public record ElementRotation(double @NotNull [] origin, char axis, double angle, boolean rescale) {

        /**
         * @return The transform of points of the element, in model units.
         */
        public @NotNull Transform transform() {
            Transform turn = Transform.rotation(this.axis, this.angle);
            if (this.rescale) {
                double factor = 1 / Math.cos(Math.toRadians(Math.abs(this.angle)));
                turn = turn.then(switch (this.axis) {
                    case 'x' -> Transform.scale(1, factor, factor);
                    case 'y' -> Transform.scale(factor, 1, factor);
                    default -> Transform.scale(factor, factor, 1);
                });
            }
            return Transform.translation(this.origin[0], this.origin[1], this.origin[2])
                    .then(turn)
                    .then(Transform.translation(-this.origin[0], -this.origin[1], -this.origin[2]));
        }
    }

    /**
     * A face of an element.
     *
     * @param uv        The texture area {@code [u1, v1, u2, v2]} in 0 to 16, or null for the default one.
     * @param texture   The texture variable or texture.
     * @param rotation  The rotation of the texture: 0, 90, 180 or 270.
     * @param tintIndex The tint, or -1.
     */
    public record Face(double @Nullable [] uv, @NotNull String texture, int rotation, int tintIndex) {
    }
}
