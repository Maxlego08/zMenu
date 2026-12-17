package fr.maxlego08.menu.animation;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.scheduler.MenuScheduler;
import fr.maxlego08.menu.api.storage.StorageManager;
import fr.maxlego08.menu.api.storage.StorageReadException;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A failed read of the animations a player has seen is tried again instead of leaving the history unread.
 */
class ZAnimationHistoryTest {

    private final UUID uniqueId = UUID.randomUUID();
    private final AtomicInteger reads = new AtomicInteger();

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(ZAnimationHistoryTest.class.getClassLoader(), new Class<?>[]{type}, handler);
    }

    private ZAnimationHistory history(int failures) {
        StorageManager storage = proxy(StorageManager.class, (proxy, method, arguments) -> switch (method.getName()) {
            case "isEnable" -> true;
            case "loadPlayedAnimations" -> {
                if (this.reads.incrementAndGet() <= failures) throw new StorageReadException("down", new RuntimeException());
                yield Map.of("intro", 42L);
            }
            default -> null;
        });
        MenuScheduler scheduler = proxy(MenuScheduler.class, (proxy, method, arguments) -> {
            if (method.getName().equals("runAsync")) ((Consumer<Object>) arguments[0]).accept(null);
            if (method.getName().equals("runLaterAsync")) ((Runnable) arguments[0]).run();
            return null;
        });
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        MenuPlugin plugin = proxy(MenuPlugin.class, (proxy, method, arguments) -> switch (method.getName()) {
            case "getStorageManager" -> storage;
            case "getScheduler" -> scheduler;
            case "getLogger" -> logger;
            default -> null;
        });
        return new ZAnimationHistory(plugin);
    }

    private Player player() {
        return proxy(Player.class, (proxy, method, arguments) -> method.getName().equals("getUniqueId") ? this.uniqueId : null);
    }

    @Test
    void aReadThatFailsOnceIsTriedAgain() {
        ZAnimationHistory history = this.history(1);
        Player player = this.player();

        history.load(player);

        assertEquals(2, this.reads.get());
        assertTrue(history.isLoaded(player));
        assertEquals(42L, history.getPlayedAt(player, "intro"));
    }

    @Test
    void aReadThatKeepsFailingStopsAfterThreeAttempts() {
        ZAnimationHistory history = this.history(Integer.MAX_VALUE);
        Player player = this.player();

        history.load(player);

        assertEquals(3, this.reads.get());
        assertFalse(history.isLoaded(player));
    }
}
