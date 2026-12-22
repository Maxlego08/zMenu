package fr.maxlego08.menu.common.canvas;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Measures and edits textures the way the client reads them for bitmap fonts.
 */
public final class TextureMetrics {

    /**
     * The alpha of the pixel that makes the client measure a glyph by its full width, unless {@code config.yml}
     * gives another one. It is not the smallest one: text shaders of resource packs that move interfaces read the
     * alpha of a glyph's corner, and move or remove that corner when it is 1, 2 or 3, which cut a panel along its
     * diagonal.
     */
    public static final int DEFAULT_MARKER_ALPHA = 16;

    /**
     * The highest alpha the client does not draw: its text shader discards a pixel under 0.1 (25.5).
     */
    public static final int MAX_MARKER_ALPHA = 25;

    private TextureMetrics() {
    }

    /**
     * Finds the width the client uses for a bitmap cell: up to its rightmost column holding a pixel that
     * is not fully transparent.
     *
     * @param image  The texture.
     * @param x      The left edge of the cell.
     * @param y      The top edge of the cell.
     * @param width  The width of the cell.
     * @param height The height of the cell.
     * @return The ink width, 0 for an empty cell.
     */
    public static int inkWidth(@NotNull BufferedImage image, int x, int y, int width, int height) {
        if (!image.getColorModel().hasAlpha()) return width;
        for (int column = width - 1; column >= 0; column--) {
            for (int row = 0; row < height; row++) {
                int px = x + column;
                int py = y + row;
                if (px >= image.getWidth() || py >= image.getHeight()) continue;
                if ((image.getRGB(px, py) >>> 24) != 0) return column + 1;
            }
        }
        return 0;
    }

    /**
     * Copies a part of a texture into a new image with an alpha channel.
     *
     * @param image  The texture.
     * @param x      The left edge.
     * @param y      The top edge.
     * @param width  The width.
     * @param height The height, which may go past the texture: the rest is transparent.
     * @return The copy.
     */
    public static @NotNull BufferedImage copy(@NotNull BufferedImage image, int x, int y, int width, int height) {
        BufferedImage copy = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                int px = x + column;
                int py = y + row;
                if (px < image.getWidth() && py < image.getHeight()) copy.setRGB(column, row, image.getRGB(px, py));
            }
        }
        return copy;
    }

    /**
     * Makes the client measure a cell by its full width, by making its top-right pixel barely visible when it is
     * fully transparent.
     *
     * @param image The image, changed in place.
     * @param x     The rightmost column of the cell.
     * @param y     The top row of the cell.
     * @param alpha The alpha of the pixel, 1 to {@link #MAX_MARKER_ALPHA}.
     */
    public static void markFullWidth(@NotNull BufferedImage image, int x, int y, int alpha) {
        if ((image.getRGB(x, y) >>> 24) == 0) image.setRGB(x, y, alpha << 24);
    }

    /**
     * @param bytes The bytes of a PNG.
     * @return The image, or null if the bytes are not an image. A grayscale PNG is turned into ARGB from its raw
     * samples, as the client reads it: {@code ImageIO} treats gray as linear and would brighten it in
     * {@code getRGB} (raw 125 read as 185). A PNG whose checksums are wrong (ItemsAdder's protected pack) is read
     * as the client reads it, ignoring them.
     */
    public static @Nullable BufferedImage read(byte @NotNull [] bytes) {
        BufferedImage image = decode(bytes);
        if (image != null) return image;
        byte[] repaired = PngRepair.repair(bytes);
        return repaired == null ? null : decode(repaired);
    }

    private static @Nullable BufferedImage decode(byte @NotNull [] bytes) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null || image.getColorModel().getColorSpace().getType() != ColorSpace.TYPE_GRAY) return image;
            return fromGray(image);
        } catch (IOException exception) {
            return null;
        }
    }

    private static @NotNull BufferedImage fromGray(@NotNull BufferedImage image) {
        Raster raster = image.getRaster();
        boolean alpha = raster.getNumBands() > 1;
        int grayMax = (1 << raster.getSampleModel().getSampleSize(0)) - 1;
        int alphaMax = alpha ? (1 << raster.getSampleModel().getSampleSize(1)) - 1 : 1;
        BufferedImage argb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int gray = Math.round(raster.getSample(x, y, 0) * 255f / grayMax);
                int a = alpha ? Math.round(raster.getSample(x, y, 1) * 255f / alphaMax) : 255;
                argb.setRGB(x, y, a << 24 | gray << 16 | gray << 8 | gray);
            }
        }
        return argb;
    }

    /**
     * @param image The image.
     * @return The image as PNG bytes.
     */
    public static byte @NotNull [] png(@NotNull BufferedImage image) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ImageIO.write(image, "png", output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot write a PNG in memory", exception);
        }
    }
}
