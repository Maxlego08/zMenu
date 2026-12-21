package fr.maxlego08.menu.common.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TooltipCenteringTest {

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    @Test
    void widthCountsEachCharacterAndBold() {
        assertEquals(6 * 3, TooltipCentering.width(Component.text("abc")));
        assertEquals(7 * 3, TooltipCentering.width(Component.text("abc").decorate(TextDecoration.BOLD)));
        assertEquals(6 + 7, TooltipCentering.width(Component.text("a").append(Component.text("b").decorate(TextDecoration.BOLD))));
    }

    @Test
    void nameIsCenteredOnTheWidestLoreLine() {
        Component name = Component.text("Shop");
        List<Component> lore = List.of(Component.text("Click here to open the shop menu"), Component.text("x"));

        TooltipCentering.Result result = TooltipCentering.center(name, lore, true, false);

        int widest = TooltipCentering.width(lore.getFirst());
        int padded = TooltipCentering.width(result.name());
        int left = padded - TooltipCentering.width(name);
        int right = widest - padded;
        assertTrue(Math.abs(left - right) <= 4, "left " + left + ", right " + right);
        assertEquals(lore, result.lore());
    }

    @Test
    void loreLinesAreCenteredAndTheWidestIsLeftAlone() {
        List<Component> lore = List.of(Component.text("A long line of lore text"), Component.text("short"));

        TooltipCentering.Result result = TooltipCentering.center(null, lore, false, true);

        assertEquals(plain(lore.getFirst()), plain(result.lore().getFirst()));
        assertTrue(plain(result.lore().get(1)).startsWith("   "), plain(result.lore().get(1)));
        assertTrue(plain(result.lore().get(1)).endsWith("short"));
    }

    @Test
    void centeringTwiceGivesTheSameLines() {
        List<Component> lore = List.of(Component.text("A long line of lore text"), Component.text("short"));

        TooltipCentering.Result once = TooltipCentering.center(Component.text("Name"), lore, true, true);
        TooltipCentering.Result twice = TooltipCentering.center(once.name(), once.lore(), true, true);

        assertEquals(plain(once.name()), plain(twice.name()));
        assertEquals(plain(once.lore().get(1)), plain(twice.lore().get(1)));
    }
}
