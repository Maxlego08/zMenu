package fr.maxlego08.menu.players;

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
