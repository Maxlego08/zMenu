package fr.maxlego08.menu.common.utils;

import fr.maxlego08.menu.api.text.MessageType;
import fr.maxlego08.menu.api.text.Placeholders;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MessagesTest {

    @AfterEach
    public void restore() {
        Messages.install(Map.of());
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static String syntax(Placeholders values) {
        return plain(MessageUtils.component(Message.COMMAND_SYNTAX_ERROR, values, null));
    }

    @Test
    public void aMessageIsCompiledOnce() {
        assertSame(Messages.get(Message.COMMAND_SYNTAX_ERROR), Messages.get(Message.COMMAND_SYNTAX_ERROR));
    }

    @Test
    public void installingReplacesTheTextsAndKeepsTheDefaultsOfTheOthers() {
        Messages.install(Map.of(Message.COMMAND_SYNTAX_ERROR, new Messages.Source(MessageType.WITHOUT_PREFIX, List.of("<gray>Usage: %syntax%"))));

        assertEquals("Usage: /zm", syntax(Placeholders.raw("syntax", "/zm")));
        assertEquals(MessageType.WITHOUT_PREFIX, Messages.get(Message.COMMAND_SYNTAX_ERROR).type());
        assertEquals("second", MessageUtils.text(Message.FORMAT_SECOND));
    }

    @Test
    public void thePrefixIsCompiledIntoThePrefixedLines() {
        Messages.install(Map.of(Message.PREFIX, new Messages.Source(MessageType.TCHAT, List.of("[Menus] "))));

        Component line = Messages.get(Message.COMMAND_SYNTAX_ERROR).prefixed().getFirst().render(Placeholders.raw("syntax", "/zm").values(), null);

        assertEquals("[Menus] You must execute the command like this: /zm", plain(line));
    }

    @Test
    public void rawValuesAreShownAsWritten() {
        assertEquals("You must execute the command like this: <red>/zm open &ashop", syntax(Placeholders.raw("syntax", "<red>/zm open &ashop")));
    }

    @Test
    public void formattedValuesKeepTheirColours() {
        Component component = MessageUtils.component(Message.COMMAND_SYNTAX_ERROR, new Placeholders().withFormatted("syntax", "<red>/zm"), null);

        assertEquals("You must execute the command like this: /zm", plain(component));
        assertTrue(component.toString().contains(NamedTextColor.RED.toString()));
    }

    @Test
    public void numbersAndComponentsAreValues() {
        assertTrue(plain(MessageUtils.component(Message.RELOAD, new Placeholders().withNumber("inventories", 3), null)).contains("3 inventories"));

        Component component = MessageUtils.component(Message.COMMAND_SYNTAX_ERROR, new Placeholders().withComponent("syntax", Component.text("/zm", NamedTextColor.RED)), null);
        assertEquals("You must execute the command like this: /zm", plain(component));
        assertTrue(component.toString().contains(NamedTextColor.RED.toString()));
    }

    @Test
    public void aMessageKnowsItsPlaceholders() {
        assertEquals(Set.of("syntax"), Message.COMMAND_SYNTAX_ERROR.placeholders());
        assertEquals(Set.of("plugin", "amount", "inventories"), Message.LIST_INFO.placeholders());
        assertEquals(Set.of(), Message.PREFIX.placeholders());
    }
}
