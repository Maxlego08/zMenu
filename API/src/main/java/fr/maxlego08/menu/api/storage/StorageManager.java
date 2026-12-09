package fr.maxlego08.menu.api.storage;

import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * zMenu's player data storage: visited worlds, played animations and the other records of its stores.
 */
public interface StorageManager extends Listener {

    /**
     * Opens the configured storage backend, creating its tables when needed.
     */
    void loadDatabase();

    /**
     * Writes every pending buffered record immediately, on the calling thread.
     *
     * <p>Records are normally buffered in memory and written by a periodic batch task. Anything
     * still buffered when the server stops is lost, which rolls player data back to the last batch.
     * This is called on shutdown, and optionally when a player disconnects, to close that window.</p>
     *
     * <p>Implementations without a write buffer can ignore this, which is why it is a default
     * no-op.</p>
     */
    default void flush() {
    }

    /**
     * Returns whether a storage backend is configured and open.
     *
     * @return true when storage is enabled
     */
    boolean isEnable();

    /**
     * Reads the worlds a player has already entered. This hits the database, so it must not be
     * called from the main thread.
     *
     * @param playerId the player
     * @return the names of the worlds visited, empty when storage is disabled
     * @throws StorageReadException when the read fails, so a failure is never taken for a player who
     *                              visited nothing
     */
    @NotNull
    Set<String> getVisitedWorlds(@NotNull UUID playerId);

    /**
     * Records that a player has entered a world.
     *
     * @param playerId  the player
     * @param worldName the name of the world
     */
    void markWorldVisited(@NotNull UUID playerId, @NotNull String worldName);

    /**
     * Reads back when a player last saw each animation that remembers itself.
     *
     * <p>This hits the database, so it must not be called from the main thread. It is meant to be
     * loaded once when the player joins and kept in memory afterwards, because a menu opens far
     * too often to ask the database each time.</p>
     *
     * @param playerId the player
     * @return the time each animation last played, in milliseconds since the epoch
     * @throws StorageReadException when the read fails, so a failure is never taken for a player who
     *                              saw nothing
     */
    @NotNull
    Map<String, Long> loadPlayedAnimations(@NotNull UUID playerId);

    /**
     * Records that a player has just seen an animation.
     *
     * @param playerId     the player
     * @param animationKey the animation, as the inventory identifies it
     * @param playedAt     when it played, in milliseconds since the epoch
     */
    void markAnimationPlayed(@NotNull UUID playerId, @NotNull String animationKey, long playedAt);

    /**
     * Forgets that a player has seen an animation, so one that only plays once plays again.
     *
     * @param playerId     the player
     * @param animationKey the animation to forget, or null to forget all of them
     */
    void clearPlayedAnimations(@NotNull UUID playerId, @Nullable String animationKey);
}
