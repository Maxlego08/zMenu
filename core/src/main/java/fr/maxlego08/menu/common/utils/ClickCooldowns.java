package fr.maxlego08.menu.common.utils;

import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The click cooldown of each player for each menu or item: a click starts the cooldown of what was clicked only, so a
 * menu with a long {@code cooldown-click-milliseconds} does not slow down the next one.
 *
 * @param <K> what identifies a menu or an item
 */
public final class ClickCooldowns<K> {

    private final Map<UUID, Map<K, Long>> ends = new ConcurrentHashMap<>();

    /**
     * @return whether the cooldown the player started for it is still running
     */
    public boolean isRunning(@NotNull UUID player, @NotNull K clicked, long now) {
        return this.remaining(player, clicked, now) > 0;
    }

    /**
     * @return the milliseconds left of the cooldown the player started for it, 0 when none is running
     */
    public long remaining(@NotNull UUID player, @NotNull K clicked, long now) {
        Map<K, Long> menus = this.ends.get(player);
        Long end = menus == null ? null : menus.get(clicked);
        return end == null ? 0 : Math.max(0, end - now);
    }

    /**
     * Starts the cooldown of the player for it, and forgets the cooldowns of the player that are over.
     */
    public void start(@NotNull UUID player, @NotNull K clicked, long now, long milliseconds) {
        Map<K, Long> menus = this.ends.computeIfAbsent(player, uuid -> new ConcurrentHashMap<>());
        menus.values().removeIf(end -> end <= now);
        if (milliseconds > 0) menus.put(clicked, now + milliseconds);
    }

    public void forget(@NotNull UUID player) {
        this.ends.remove(player);
    }
}
