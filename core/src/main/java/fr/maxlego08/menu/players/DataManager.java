package fr.maxlego08.menu.players;

import fr.maxlego08.menu.api.variable.VariableRef;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The player variables seen by the {@code /zm players} commands, a view of the
 * {@link fr.maxlego08.menu.api.variable.VariableService}.
 */
public interface DataManager {

    @NotNull
    Optional<PlayerData> getPlayer(@NotNull UUID uniqueId);

    @NotNull
    CompletableFuture<PlayerData> loadPlayer(@NotNull UUID uniqueId);

    @NotNull
    PlayerData getOrCreate(@NotNull UUID uniqueId);

    void addData(@NotNull UUID uniqueId, @NotNull Data data);

    /**
     * Tells whether a variable can be read now. When its owner is not in memory yet, they are read in the background.
     *
     * @param ref the variable
     * @return true when the variables of its owner are in memory
     */
    boolean isInMemory(@NotNull VariableRef ref);

    /**
     * Reads a variable from memory, or its default of {@code default_values.yml}.
     *
     * @param ref the variable
     * @return the value, empty when it is missing or expired and has no default
     */
    @NotNull
    Optional<String> findValue(@NotNull VariableRef ref);

    /**
     * Turns {@code true} into {@code false}, and {@code false} or a missing value into {@code true}. A missing value
     * counts as its default of {@code default_values.yml}. Another value is reported and left as it is.
     *
     * @param ref     the variable
     * @param seconds how long the new value lasts, 0 or less to keep the expiry of the current one
     */
    void toggle(@NotNull VariableRef ref, long seconds);

    @NotNull
    Optional<Data> getData(@NotNull UUID uniqueId, @NotNull String key);

    List<String> getKeys(@NotNull UUID playerId);

    void clearAll();

    void clearPlayer(@NotNull UUID uniqueId);

    void loadDefaultValues();

    void loadPlayers();

    @NotNull
    List<String> getKeys();

    void clearKey(@NotNull String key);

    void convertOldDatas(@NotNull CommandSender sender);
}
