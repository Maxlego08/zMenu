package fr.maxlego08.menu.storage;

import fr.maxlego08.menu.api.storage.spi.StorageEvent;
import fr.maxlego08.menu.api.variable.VariableRef;
import fr.maxlego08.menu.api.variable.VariableScope;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Every event survives the flat fields brokers send, and fields no event matches are dropped, so a
 * server ignores the events of a newer version.
 */
class StorageEventsTest {

    @Test
    void everyEventIsReadBackAsSent() {
        UUID playerId = UUID.randomUUID();
        List<StorageEvent> events = List.of(
                new StorageEvent.VariableChanged("a", VariableRef.player(playerId, "coins")),
                new StorageEvent.NameCleared("a", VariableScope.GLOBAL, "season"),
                new StorageEvent.OwnerCleared("a", VariableScope.PLAYER, playerId.toString()),
                new StorageEvent.ScopeCleared("a", VariableScope.PLAYER),
                new StorageEvent.SessionReleased("a", playerId),
                new StorageEvent.SessionFlushRequested("b", playerId, UUID.randomUUID()),
                new StorageEvent.SessionFlushed("a", playerId, UUID.randomUUID()));

        for (StorageEvent event : events) {
            assertEquals(event, StorageEvents.fromFields(StorageEvents.toFields(event)));
        }
    }

    @Test
    void anUnknownTypeIsDropped() {
        Map<String, String> fields = new HashMap<>(StorageEvents.toFields(new StorageEvent.SessionReleased("a", UUID.randomUUID())));
        fields.put("type", "session-something-newer");

        assertNull(StorageEvents.fromFields(fields));
    }

    @Test
    void aMalformedIdIsDropped() {
        Map<String, String> fields = new HashMap<>(StorageEvents.toFields(new StorageEvent.SessionFlushed("a", UUID.randomUUID(), UUID.randomUUID())));
        fields.put("name", "not-an-id");

        assertNull(StorageEvents.fromFields(fields));
        fields.put("type", "session");
        fields.put("owner", "not-an-id");
        assertNull(StorageEvents.fromFields(fields));
    }
}
