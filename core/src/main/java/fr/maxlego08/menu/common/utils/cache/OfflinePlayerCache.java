package fr.maxlego08.menu.common.utils.cache;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Finds players by name for menus, without ever waiting on a profile lookup on a server thread. A name the server
 * does not know yet is looked up in the background, and until it is found the player is the one the server would
 * give in offline mode (never played). Bounded: past {@link #MAX_SIZE} names, the cache starts again empty.
 */
public class OfflinePlayerCache {

    private static final int MAX_SIZE = 5000;
    private static final Map<String, OfflinePlayer> offlinePlayer = new ConcurrentHashMap<>();
    private static final Set<String> lookingUp = ConcurrentHashMap.newKeySet();

    /**
     * Get the OfflinePlayer object with cache.
     *
     * @param playerName the player name.
     */
    @NotNull
    public static OfflinePlayer get(@NotNull String playerName) {
        Player player = Bukkit.getPlayer(playerName);
        if (player != null) return player;

        OfflinePlayer cached = offlinePlayer.get(playerName);
        if (cached != null) return cached;

        OfflinePlayer known = Bukkit.getOfflinePlayerIfCached(playerName);
        if (known != null) return remember(playerName, known);

        if (!Bukkit.isPrimaryThread()) return remember(playerName, Bukkit.getOfflinePlayer(playerName));

        if (lookingUp.add(playerName)) {
            CompletableFuture.runAsync(() -> {
                try {
                    remember(playerName, Bukkit.getOfflinePlayer(playerName));
                } finally {
                    lookingUp.remove(playerName);
                }
            });
        }
        return Bukkit.getOfflinePlayer(UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes(StandardCharsets.UTF_8)));
    }

    private static OfflinePlayer remember(String playerName, OfflinePlayer player) {
        if (offlinePlayer.size() >= MAX_SIZE) offlinePlayer.clear();
        offlinePlayer.put(playerName, player);
        return player;
    }

    public static void clearCache(){
        offlinePlayer.clear();
    }
}
