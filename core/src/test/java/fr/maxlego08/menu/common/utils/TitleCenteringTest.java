package fr.maxlego08.menu.common.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TitleCenteringTest {

    private static int spaces(Component centered) {
        return ((TextComponent) centered.children().getFirst()).content().length();
    }

    @Test
    void everyLengthEndsAtMostTwoPixelsFromTheMiddle() {
        for (int length = 1; length <= 25; length++) {
            Component title = Component.text("a".repeat(length));
            Component centered = TitleCentering.center(title);
            int left = TooltipCentering.width(centered) - TooltipCentering.width(title);
            int right = TitleCentering.TITLE_WIDTH - TooltipCentering.width(centered);
            assertTrue(Math.abs(left - right) <= 4, length + " letters: " + left + " left, " + right + " right");
        }
    }

    @Test
    void aBoldTitleIsWiderSoItGetsFewerSpaces() {
        Component plain = Component.text("My little shop");
        assertTrue(spaces(TitleCentering.center(plain.decorate(TextDecoration.BOLD))) < spaces(TitleCentering.center(plain)));
    }

    @Test
    void theTitleKeepsItsStyleAndTheSpacesHaveNone() {
        Component title = Component.text("Shop", NamedTextColor.GOLD, TextDecoration.UNDERLINED);
        Component centered = TitleCentering.center(title);
        assertEquals(title, centered.children().get(1));
        assertTrue(centered.style().isEmpty());
        assertTrue(centered.children().getFirst().style().isEmpty());
    }

    @Test
    void anEmptyTitleOrOneAsWideAsTheWindowIsLeftAlone() {
        Component wide = Component.text("a".repeat(40));
        assertSame(wide, TitleCentering.center(wide));
        assertSame(Component.empty(), TitleCentering.center(Component.empty()));
    }
}
