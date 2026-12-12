package fr.maxlego08.menu.dialog.canvas.icon;

import org.jetbrains.annotations.NotNull;

/**
 * The light of an item in the GUI, as the client computes it (read from the 26.2 and 26.4 client jars):
 * <ul>
 *     <li>{@code GuiItemAtlas} draws each item at full light ({@code 15728880}), with the lights of
 *     {@code Lighting.Entry.ITEMS_3D} when the model is lit from the side, {@code ITEMS_FLAT} otherwise;</li>
 *     <li>{@code Lighting}: the directions {@code (0.2, 1, -0.7)} and {@code (-0.2, 1, 0.7)}, turned by
 *     {@code rotateYXZ(1.0821041, 3.2375858, 0)} then {@code rotateYXZ(-0.3926991, 2.3561945, 0)} for 3D items
 *     ({@code scaling(1, -1, 1)} first, undone by the GUI's flipped Y), by {@code rotationY(-0.3926991)} then
 *     {@code rotateX(2.3561945)} for flat ones;</li>
 *     <li>{@code light.glsl}: {@code min(1, 0.6 * (max(0, l0·n) + max(0, l1·n)) + 0.4)};</li>
 *     <li>the lightmap at full light is white, and items get no per-face shade.</li>
 * </ul>
 * A block's top is 1, its left side 0.65 and its right side 0.40; the front of a flat item is 1.
 */
public final class GuiLighting {

    private static final double AMBIENT = 0.4;
    private static final double DIFFUSE = 0.6;
    private static final double[][] ITEMS_3D;
    private static final double[][] ITEMS_FLAT;

    static {
        Transform side = yxz(1.0821041, 3.2375858).then(yxz(-0.3926991, 2.3561945));
        ITEMS_3D = new double[][]{unit(side.point(0.2, 1.0, -0.7)), unit(side.point(-0.2, 1.0, 0.7))};
        Transform flat = Transform.scale(1, -1, 1)
                .then(Transform.rotation('y', Math.toDegrees(-0.3926991)))
                .then(Transform.rotation('x', Math.toDegrees(2.3561945)));
        ITEMS_FLAT = new double[][]{unit(flat.point(0.2, 1.0, -0.7)), unit(flat.point(-0.2, 1.0, 0.7))};
    }

    private GuiLighting() {
    }

    private static @NotNull Transform yxz(double y, double x) {
        return Transform.rotation('y', Math.toDegrees(y)).then(Transform.rotation('x', Math.toDegrees(x)));
    }

    private static double @NotNull [] unit(double @NotNull [] v) {
        double length = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return new double[]{v[0] / length, v[1] / length, v[2] / length};
    }

    /**
     * @param light  How the model is lit.
     * @param shade  Unused by the client for items; kept for elements read from models.
     * @param normal The face's unit normal in the GUI's view (Y up, Z towards the player).
     * @return The brightness, 0.4 to 1.
     */
    public static double brightness(@NotNull BlockModel.GuiLight light, boolean shade, double @NotNull [] normal) {
        double[][] lights = light == BlockModel.GuiLight.SIDE ? ITEMS_3D : ITEMS_FLAT;
        double first = Math.max(0, dot(lights[0], normal));
        double second = Math.max(0, dot(lights[1], normal));
        return Math.min(1.0, (first + second) * DIFFUSE + AMBIENT);
    }

    private static double dot(double @NotNull [] a, double @NotNull [] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }
}
