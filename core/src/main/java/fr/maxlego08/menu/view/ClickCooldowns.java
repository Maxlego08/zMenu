package fr.maxlego08.menu.view;

import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The click cooldown of each player in each menu: a click in a menu starts the cooldown of that menu only, with the
 * {@code cooldown-click-milliseconds} of the menu, so a menu with a long cooldown does not slow down the next one.
 */
final class ClickCooldowns {

    private final Map<UUID, Map<Key, Long>> ends = new ConcurrentHashMap<>();

    /**
     * @return whether the cooldown the player started in the menu is still running
     */
    boolean isRunning(@NotNull UUID player, @NotNull Key menu, long now) {
        Map<Key, Long> menus = this.ends.get(player);
        if (menus == null) return false;
        Long end = menus.get(menu);
        return end != null && end > now;
    }

    /**
     * Starts the cooldown of the player in the menu, and forgets the cooldowns of the player that are over.
     */
    void start(@NotNull UUID player, @NotNull Key menu, long now, long milliseconds) {
        Map<Key, Long> menus = this.ends.computeIfAbsent(player, uuid -> new ConcurrentHashMap<>());
        menus.values().removeIf(end -> end <= now);
        if (milliseconds > 0) menus.put(menu, now + milliseconds);
    }

    void forget(@NotNull UUID player) {
        this.ends.remove(player);
    }
}
