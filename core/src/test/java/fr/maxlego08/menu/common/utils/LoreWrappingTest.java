package fr.maxlego08.menu.common.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoreWrappingTest {

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(line -> PlainTextComponentSerializer.plainText().serialize(line)).toList();
    }

    @Test
    void aLineBreaksBetweenWordsAndEveryPartFits() {
        List<Component> wrapped = LoreWrapping.wrap(List.of(Component.text("A long description that no longer needs to be cut by hand.")), 120);
        assertEquals("A long description that no longer needs to be cut by hand.", String.join(" ", plain(wrapped)));
        assertTrue(wrapped.size() > 1);
        for (Component line : wrapped) assertTrue(TooltipCentering.width(line) <= 120, plain(List.of(line)).toString());
    }

    @Test
    void aLoreThatFitsIsGivenBackAsItIs() {
        List<Component> lore = List.of(Component.text("Short"), Component.empty(), Component.text("Lines"));
        assertSame(lore, LoreWrapping.wrap(lore, 200));
        List<Component> tooWide = List.of(Component.text("aaaa ".repeat(30)));
        assertSame(tooWide, LoreWrapping.wrap(tooWide, 0));
    }

    @Test
    void theOtherLinesAreKeptInTheirOrderEmptyOnesIncluded() {
        List<Component> wrapped = LoreWrapping.wrap(List.of(Component.text("first"), Component.empty(), Component.text("aaaa bbbb"), Component.empty(), Component.text("last")), 40);
        assertEquals(List.of("first", "", "aaaa", "bbbb", "", "last"), plain(wrapped));
    }

    @Test
    void theStyleOfTheLineCarriesOnToTheNextOnes() {
        Component line = Component.text("aaaa bbbb", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)
                .append(Component.text(" cccc", NamedTextColor.RED));
        List<Component> wrapped = LoreWrapping.wrap(List.of(line), 40);
        assertEquals(List.of("aaaa", "bbbb", "cccc"), plain(wrapped));
        assertEquals(NamedTextColor.GRAY, wrapped.get(1).children().getFirst().color());
        assertEquals(NamedTextColor.RED, wrapped.get(2).children().getFirst().color());
        for (Component part : wrapped) {
            assertEquals(TextDecoration.State.FALSE, part.children().getFirst().decoration(TextDecoration.ITALIC));
        }
    }

    @Test
    void boldLettersAreWider() {
        Component line = Component.text("aaaa bbbb");
        assertEquals(1, LoreWrapping.wrap(List.of(line), 52).size());
        assertEquals(2, LoreWrapping.wrap(List.of(line.decorate(TextDecoration.BOLD)), 52).size());
    }

    @Test
    void aWordWiderThanTheWidthIsCut() {
        assertEquals(List.of("aaaaa", "aaaaa", "aa bb"), plain(LoreWrapping.wrap(List.of(Component.text("a".repeat(12) + " bb")), 30)));
    }

    @Test
    void whatIsNotTextIsKeptWhole() {
        Component line = Component.text("aaaa bbbb ").append(Component.translatable("item.sword", NamedTextColor.GOLD)).append(Component.text(" cccc"));
        List<Component> wrapped = LoreWrapping.wrap(List.of(line), 60);
        long translations = wrapped.stream().flatMap(part -> part.children().stream())
                .filter(child -> child instanceof TranslatableComponent translatable && translatable.key().equals("item.sword") && NamedTextColor.GOLD.equals(child.color()))
                .count();
        assertEquals(1, translations);
        assertEquals("aaaa bbbb item.sword cccc", String.join(" ", plain(wrapped)));
    }

    @Test
    void wrappingTwiceChangesNothing() {
        List<Component> once = LoreWrapping.wrap(List.of(Component.text("aaaa bbbb cccc dddd")), 60);
        assertSame(once, LoreWrapping.wrap(once, 60));
    }

    @Test
    void theLoreNeverHasMoreLinesThanTheGameAccepts() {
        assertEquals(256, LoreWrapping.wrap(List.of(Component.text("aaa ".repeat(1000))), 20).size());
    }
}
