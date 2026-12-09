package fr.maxlego08.menu.dialog.canvas.element;

import fr.maxlego08.menu.api.dialog.canvas.GlyphCell;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ItemSlotWidthTest {

    private static ResolvedGlyph icon(int inkWidth, int height) {
        GlyphCell cell = new GlyphCell(Key.key("minecraft", "item/potion.png"), 1, 1, 0, 0, 16, 16, height, inkWidth, null, null, 0);
        return new ResolvedGlyph("minecraft:item/potion", List.of(cell), false);
    }

    @Test
    public void theAmountFollowsTheSlotAndNotTheInk() {
        assertEquals(16, ItemElement.slotWidth(icon(16, 16)));
        assertEquals(16, ItemElement.slotWidth(icon(11, 16)));
        assertEquals(16, ItemElement.slotWidth(icon(0, 16)));
        assertEquals(32, ItemElement.slotWidth(icon(9, 32)));
    }
}
