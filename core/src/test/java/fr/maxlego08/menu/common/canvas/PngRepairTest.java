package fr.maxlego08.menu.common.canvas;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class PngRepairTest {

    /**
     * Breaks every chunk CRC and the zlib checksum, as ItemsAdder's protected pack does.
     */
    private static byte[] protect(byte[] png) {
        byte[] broken = png.clone();
        int offset = 8;
        while (offset + 12 <= broken.length) {
            int length = ((broken[offset] & 0xFF) << 24) | ((broken[offset + 1] & 0xFF) << 16) | ((broken[offset + 2] & 0xFF) << 8) | (broken[offset + 3] & 0xFF);
            String type = new String(broken, offset + 4, 4, StandardCharsets.US_ASCII);
            int crc = offset + 8 + length;
            broken[crc] ^= 0x5A;
            if (type.equals("IDAT")) broken[crc - 1] ^= 0x33;
            offset = crc + 4;
        }
        return broken;
    }

    @Test
    void aPngWithWrongChecksumsIsReadAsTheClientReadsIt() {
        BufferedImage image = new BufferedImage(4, 2, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(1, 0, 0xFFAA2211);
        image.setRGB(3, 1, 0x80112233);
        byte[] broken = protect(TextureMetrics.png(image));
        BufferedImage read = TextureMetrics.read(broken);
        assertNotNull(read);
        assertEquals(0xFFAA2211, read.getRGB(1, 0));
        assertEquals(0x80112233, read.getRGB(3, 1));
        assertEquals(0, read.getRGB(0, 0));
    }

    @Test
    void whatIsNotAWholePngIsRefused() {
        byte[] png = TextureMetrics.png(new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB));
        assertNull(PngRepair.repair("not a png".getBytes(StandardCharsets.UTF_8)));
        assertNull(PngRepair.repair(Arrays.copyOf(png, png.length - 12)));
        assertNull(TextureMetrics.read(Arrays.copyOf(protect(png), 40)));
    }
}
