package fr.maxlego08.menu.dialog.canvas;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * What the clients last answered to each resource pack they still have. A client says nothing when the server
 * removes a pack, so the answers of removed packs are forgotten when the removal is sent: a pack that failed
 * must not count once another one replaced it. Safe to use from any thread.
 */
final class PackAnswers {

    private static final UUID UNKNOWN_PACK = new UUID(0L, 0L);

    private final Map<UUID, Answers> players = new ConcurrentHashMap<>();

    /**
     * @param player The player.
     * @param pack   The pack the client answered for, or null when the client sent no id.
     * @param loaded True if the pack loaded, false if it was declined or failed.
     */
    void report(@NotNull UUID player, @Nullable UUID pack, boolean loaded) {
        this.players.compute(player, (uuid, current) -> {
            Map<UUID, Boolean> packs = new HashMap<>(current == null ? Map.of() : current.packs());
            packs.put(pack == null ? UNKNOWN_PACK : pack, loaded);
            return new Answers(Map.copyOf(packs), System.currentTimeMillis());
        });
    }

    /**
     * @param player The player.
     * @param pack   The pack removed from the client, or null when all of them are.
     */
    void forget(@NotNull UUID player, @Nullable UUID pack) {
        if (pack == null) {
            this.players.remove(player);
            return;
        }
        this.players.computeIfPresent(player, (uuid, current) -> {
            if (!current.packs().containsKey(pack)) return current;
            Map<UUID, Boolean> packs = new HashMap<>(current.packs());
            packs.remove(pack);
            return packs.isEmpty() ? null : new Answers(Map.copyOf(packs), current.reportedAt());
        });
    }

    /**
     * @param player The player.
     * @return False if a pack the client was sent was declined or failed, true if they all loaded, or an empty
     * result when nothing was reported.
     */
    @NotNull
    Optional<Boolean> status(@NotNull UUID player) {
        Answers answers = this.players.get(player);
        return answers == null ? Optional.empty() : Optional.of(!answers.packs().containsValue(false));
    }

    /**
     * @param player The player.
     * @param pack   A pack.
     * @return True if that pack loaded, false if it was declined or failed, or an empty result when nothing was
     * reported for it.
     */
    @NotNull
    Optional<Boolean> status(@NotNull UUID player, @NotNull UUID pack) {
        Answers answers = this.players.get(player);
        return answers == null ? Optional.empty() : Optional.ofNullable(answers.packs().get(pack));
    }

    /**
     * Forgets the players who left during the configuration phase, which no event reports.
     *
     * @param maxAgeMillis How long an answer is kept for a player who is not online.
     * @param online       Whether a player is online.
     */
    void prune(long maxAgeMillis, @NotNull Predicate<UUID> online) {
        long now = System.currentTimeMillis();
        this.players.entrySet().removeIf(entry -> now - entry.getValue().reportedAt() > maxAgeMillis && !online.test(entry.getKey()));
    }

    /**
     * @param packs      By pack id, true if the pack loaded, false if it was declined or failed.
     * @param reportedAt When the last answer was reported.
     */
    private record Answers(@NotNull Map<UUID, Boolean> packs, long reportedAt) {
    }
}
