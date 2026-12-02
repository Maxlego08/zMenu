package fr.maxlego08.menu.save;

import fr.maxlego08.menu.api.text.MessageType;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.Messages;
import dev.dejvokep.boostedyaml.YamlDocument;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MessageLoaderTest {

    private static YamlDocument yaml(String text) throws IOException {
        return YamlDocument.create(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void theThreeFormsAreRead() throws IOException {
        Map<Message, Messages.Source> sources = MessageLoader.read(yaml("""
                command-syntax-error: "Usage: %syntax%"
                reload:
                  - "one"
                  - "two"
                reload-inventory:
                  type: ACTION
                  message: "action %inventories%"
                """));

        assertEquals(new Messages.Source(MessageType.TCHAT, List.of("Usage: %syntax%")), sources.get(Message.COMMAND_SYNTAX_ERROR));
        assertEquals(new Messages.Source(MessageType.TCHAT, List.of("one", "two")), sources.get(Message.RELOAD));
        assertEquals(new Messages.Source(MessageType.ACTION, List.of("action %inventories%")), sources.get(Message.RELOAD_INVENTORY));
        assertNull(sources.get(Message.PREFIX));
    }

    @Test
    public void theMissingMessagesAreWritten() throws IOException {
        YamlDocument configuration = yaml("prefix: \"[x] \"\n");
        Map<Message, Messages.Source> sources = MessageLoader.read(configuration);

        assertTrue(MessageLoader.addMissing(configuration, sources));

        assertEquals("[x] ", configuration.getString("prefix"));
        assertEquals(Message.COMMAND_SYNTAX_ERROR.defaultLines().getFirst(), configuration.getString("command-syntax-error"));
        assertEquals(Message.values().length, MessageLoader.read(configuration).size());
    }

    @Test
    public void aTimeMessageWithFormatCodesIsReset() throws IOException {
        YamlDocument configuration = yaml("time-second: \"%02d %s\"\n");
        Map<Message, Messages.Source> sources = MessageLoader.read(configuration);

        assertEquals(List.of(Message.TIME_SECOND), MessageLoader.resetLegacyTimes(configuration, sources));
        MessageLoader.addMissing(configuration, sources);

        assertFalse(sources.containsKey(Message.TIME_SECOND));
        assertEquals(Message.TIME_SECOND.defaultLines().getFirst(), configuration.getString("time-second"));
    }
}
