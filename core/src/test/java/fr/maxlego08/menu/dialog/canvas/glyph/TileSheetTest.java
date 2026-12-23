package fr.maxlego08.menu.dialog.canvas.glyph;

import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.dialog.canvas.GlyphCell;
import fr.maxlego08.menu.common.canvas.TextureMetrics;
import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TileSheetTest {

    private static final Key TEXTURE = Key.key("zmenu", "font/canvas/panel.png");

    /**
     * Text shaders of other packs read the alpha of a glyph's corner and move or remove that corner when it is
     * 1, 2 or 3: a panel then loses one of its two triangles.
     */
    @Test
    public void everyTileIsMarkedOutsideTheAlphasTextShadersReserve() {
        TileSheet.Result result = TileSheet.tile(new BufferedImage(300, 300, BufferedImage.TYPE_INT_ARGB), TEXTURE, ZMenuSettings.DIALOG_CANVAS_WIDTH_MARKER_ALPHA.defaultValue());

        assertEquals(4, result.cells().size());
        for (GlyphCell cell : result.cells()) {
            int x = cell.column() * cell.cellWidth();
            int y = cell.row() * cell.cellHeight();
            int alpha = result.image().getRGB(x + cell.cellWidth() - 1, y) >>> 24;
            assertTrue(alpha > 3, "alpha " + alpha + " is reserved by text shaders");
            assertTrue(alpha / 255f < 0.1f, "alpha " + alpha + " is drawn by the client");
            assertEquals(cell.cellWidth(), TextureMetrics.inkWidth(result.image(), x, y, cell.cellWidth(), cell.cellHeight()));
        }
    }

    @Test
    public void theMarkHasTheGivenAlpha() {
        TileSheet.Result result = TileSheet.tile(new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB), TEXTURE, 20);

        assertEquals(20, result.image().getRGB(7, 0) >>> 24);
    }

    @Test
    public void aVisibleCornerIsKept() {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(7, 0, 0xFF336699);

        assertEquals(0xFF336699, TileSheet.tile(image, TEXTURE, ZMenuSettings.DIALOG_CANVAS_WIDTH_MARKER_ALPHA.defaultValue()).image().getRGB(7, 0));
    }
}
