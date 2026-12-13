package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * An affine transform of 3D points: a 3×3 matrix and a translation, stored as three rows of four numbers.
 */
public final class Transform {

    /**
     * The transform that changes nothing.
     */
    public static final Transform IDENTITY = new Transform(new double[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0});

    private final double[] m;

    private Transform(double @NotNull [] m) {
        this.m = m;
    }

    /**
     * @param x The X translation.
     * @param y The Y translation.
     * @param z The Z translation.
     * @return A translation.
     */
    public static @NotNull Transform translation(double x, double y, double z) {
        return new Transform(new double[]{1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z});
    }

    /**
     * @param x The X scale.
     * @param y The Y scale.
     * @param z The Z scale.
     * @return A scale.
     */
    public static @NotNull Transform scale(double x, double y, double z) {
        return new Transform(new double[]{x, 0, 0, 0, 0, y, 0, 0, 0, 0, z, 0});
    }

    /**
     * @param axis    The axis: {@code x}, {@code y} or {@code z}.
     * @param degrees The angle, counter-clockwise looking from the positive end of the axis.
     * @return A rotation.
     */
    public static @NotNull Transform rotation(char axis, double degrees) {
        double radians = Math.toRadians(degrees);
        double c = Math.cos(radians);
        double s = Math.sin(radians);
        return switch (axis) {
            case 'x' -> new Transform(new double[]{1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0});
            case 'y' -> new Transform(new double[]{c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0});
            default -> new Transform(new double[]{c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0});
        };
    }

    /**
     * @param x The X part.
     * @param y The Y part.
     * @param z The Z part.
     * @param w The W part.
     * @return The rotation of a quaternion (normalised first).
     */
    public static @NotNull Transform quaternion(double x, double y, double z, double w) {
        double length = Math.sqrt(x * x + y * y + z * z + w * w);
        if (length == 0) return IDENTITY;
        x /= length;
        y /= length;
        z /= length;
        w /= length;
        return new Transform(new double[]{
                1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w), 0,
                2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w), 0,
                2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y), 0});
    }

    /**
     * Reads a {@code transformation} of an item model definition: a matrix of 16 numbers (row-major), or an
     * object with {@code translation}, {@code left_rotation}, {@code scale} and {@code right_rotation}.
     *
     * @param json The transformation, or null.
     * @return The transform, the identity when there is none or it cannot be read.
     */
    public static @NotNull Transform read(@Nullable JsonElement json) {
        if (json == null || json.isJsonNull()) return IDENTITY;
        try {
            if (json.isJsonArray()) {
                JsonArray array = json.getAsJsonArray();
                if (array.size() != 16) return IDENTITY;
                double[] m = new double[12];
                for (int i = 0; i < 12; i++) m[i] = array.get(i).getAsDouble();
                return new Transform(m);
            }
            JsonObject object = json.getAsJsonObject();
            double[] translation = vector(object.get("translation"), 3, 0);
            double[] scale = vector(object.get("scale"), 3, 1);
            Transform left = rotationOf(object.get("left_rotation"));
            Transform right = rotationOf(object.get("right_rotation"));
            return translation(translation[0], translation[1], translation[2])
                    .then(left)
                    .then(scale(scale[0], scale[1], scale[2]))
                    .then(right);
        } catch (RuntimeException exception) {
            return IDENTITY;
        }
    }

    private static @NotNull Transform rotationOf(@Nullable JsonElement json) {
        if (json == null || json.isJsonNull()) return IDENTITY;
        if (json.isJsonArray()) {
            double[] q = vector(json, 4, 0);
            return quaternion(q[0], q[1], q[2], q[3]);
        }
        JsonObject object = json.getAsJsonObject();
        if (object.has("axis")) {
            double[] axis = vector(object.get("axis"), 3, 0);
            double angle = object.get("angle").getAsDouble();
            double half = angle / 2;
            double length = Math.sqrt(axis[0] * axis[0] + axis[1] * axis[1] + axis[2] * axis[2]);
            if (length == 0) return IDENTITY;
            double s = Math.sin(half) / length;
            return quaternion(axis[0] * s, axis[1] * s, axis[2] * s, Math.cos(half));
        }
        return IDENTITY;
    }

    /**
     * Reads the numbers of a JSON array.
     *
     * @param json     The array, or null.
     * @param size     The number of values.
     * @param fallback The value of a missing one.
     * @return The values.
     */
    static double @NotNull [] vector(@Nullable JsonElement json, int size, double fallback) {
        double[] values = new double[size];
        Arrays.fill(values, fallback);
        if (json == null || !json.isJsonArray()) return values;
        JsonArray array = json.getAsJsonArray();
        for (int i = 0; i < size && i < array.size(); i++) values[i] = array.get(i).getAsDouble();
        return values;
    }

    /**
     * @param inner The transform applied first.
     * @return {@code this ∘ inner}: {@code inner}, then this one.
     */
    public @NotNull Transform then(@NotNull Transform inner) {
        double[] a = this.m;
        double[] b = inner.m;
        double[] r = new double[12];
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 4; column++) {
                double value = a[row * 4] * b[column] + a[row * 4 + 1] * b[4 + column] + a[row * 4 + 2] * b[8 + column];
                if (column == 3) value += a[row * 4 + 3];
                r[row * 4 + column] = value;
            }
        }
        return new Transform(r);
    }

    /**
     * @return The transform that undoes this one, or the identity when the matrix flattens space.
     */
    public @NotNull Transform inverse() {
        double a = this.m[0], b = this.m[1], c = this.m[2];
        double d = this.m[4], e = this.m[5], f = this.m[6];
        double g = this.m[8], h = this.m[9], i = this.m[10];
        double determinant = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
        if (Math.abs(determinant) < 1e-12) return IDENTITY;
        double[] r = new double[12];
        r[0] = (e * i - f * h) / determinant;
        r[1] = (c * h - b * i) / determinant;
        r[2] = (b * f - c * e) / determinant;
        r[4] = (f * g - d * i) / determinant;
        r[5] = (a * i - c * g) / determinant;
        r[6] = (c * d - a * f) / determinant;
        r[8] = (d * h - e * g) / determinant;
        r[9] = (b * g - a * h) / determinant;
        r[10] = (a * e - b * d) / determinant;
        for (int row = 0; row < 3; row++) {
            r[row * 4 + 3] = -(r[row * 4] * this.m[3] + r[row * 4 + 1] * this.m[7] + r[row * 4 + 2] * this.m[11]);
        }
        return new Transform(r);
    }

    /**
     * @return Whether this transform changes nothing.
     */
    public boolean isIdentity() {
        return this.equals(IDENTITY);
    }

    /**
     * @return The matrix as an item model {@code transformation}: 16 numbers, row by row.
     */
    public @NotNull JsonArray toJson() {
        JsonArray array = new JsonArray();
        for (double value : this.m) array.add(value);
        array.add(0);
        array.add(0);
        array.add(0);
        array.add(1);
        return array;
    }

    /**
     * @param x The X of the point.
     * @param y The Y of the point.
     * @param z The Z of the point.
     * @return The moved point.
     */
    public double @NotNull [] point(double x, double y, double z) {
        return new double[]{
                this.m[0] * x + this.m[1] * y + this.m[2] * z + this.m[3],
                this.m[4] * x + this.m[5] * y + this.m[6] * z + this.m[7],
                this.m[8] * x + this.m[9] * y + this.m[10] * z + this.m[11]};
    }

    /**
     * Turns a direction, as a normal of a face: by the inverse transpose of the matrix, normalised.
     *
     * @param x The X of the direction.
     * @param y The Y of the direction.
     * @param z The Z of the direction.
     * @return The turned unit direction, or {@code (0, 0, 0)} when the matrix flattens it.
     */
    public double @NotNull [] normal(double x, double y, double z) {
        double a = this.m[0], b = this.m[1], c = this.m[2];
        double d = this.m[4], e = this.m[5], f = this.m[6];
        double g = this.m[8], h = this.m[9], i = this.m[10];
        double nx = (e * i - f * h) * x + (f * g - d * i) * y + (d * h - e * g) * z;
        double ny = (c * h - b * i) * x + (a * i - c * g) * y + (b * g - a * h) * z;
        double nz = (b * f - c * e) * x + (c * d - a * f) * y + (a * e - b * d) * z;
        double determinant = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
        if (determinant < 0) {
            nx = -nx;
            ny = -ny;
            nz = -nz;
        }
        double length = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1e-12) return new double[]{0, 0, 0};
        return new double[]{nx / length, ny / length, nz / length};
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Transform transform && Arrays.equals(this.m, transform.m);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(this.m);
    }

    @Override
    public String toString() {
        return "Transform" + Arrays.toString(this.m);
    }
}
