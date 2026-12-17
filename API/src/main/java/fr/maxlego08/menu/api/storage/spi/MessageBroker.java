package fr.maxlego08.menu.api.storage.spi;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Carries {@link StorageEvent}s between the servers that share a store.
 *
 * <p>A provider offers its broker through {@link StorageProvider#broker()}; it is opened and
 * closed with the provider.</p>
 */
@ApiStatus.Experimental
public interface MessageBroker {

    /**
     * Sends events to the other servers. They are sent after every write made before this call,
     * so a server receiving an event reads the new value.
     *
     * @param events the events to send, in order
     * @return a future completed once sent
     */
    @NotNull
    CompletableFuture<Void> publish(@NotNull List<StorageEvent> events);

    /**
     * Receives the events of the other servers, on a background thread. Events of this server are
     * not delivered.
     *
     * @param listener called with each received event
     */
    void subscribe(@NotNull Consumer<StorageEvent> listener);

    /**
     * Asks for the events of the other servers to be received as soon as possible for a while,
     * because this server waits for an answer, such as a {@link StorageEvent.SessionFlushed}. A
     * broker that reads events every few seconds reads them more often; one that receives them as
     * they are sent does nothing, which is the default.
     *
     * @param durationMillis how long this server waits
     */
    default void pollSoon(long durationMillis) {
    }
}
