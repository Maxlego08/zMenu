package fr.maxlego08.menu.common.utils;

import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClickCooldownsTest {

    private static final Key SHOP = Key.key("zmenu", "shop");
    private static final Key MAIN = Key.key("zmenu", "main");

    @Test
    void aCooldownOnlyAppliesToItsMenuAndEnds() {
        ClickCooldowns<Key> cooldowns = new ClickCooldowns<>();
        UUID player = UUID.randomUUID();

        cooldowns.start(player, SHOP, 1_000, 500);

        assertTrue(cooldowns.isRunning(player, SHOP, 1_200));
        assertFalse(cooldowns.isRunning(player, MAIN, 1_200));
        assertFalse(cooldowns.isRunning(UUID.randomUUID(), SHOP, 1_200));
        assertFalse(cooldowns.isRunning(player, SHOP, 1_500));
    }

    @Test
    void aZeroCooldownStartsNothingAndForgetClearsThePlayer() {
        ClickCooldowns<Key> cooldowns = new ClickCooldowns<>();
        UUID player = UUID.randomUUID();

        cooldowns.start(player, SHOP, 1_000, 0);
        assertFalse(cooldowns.isRunning(player, SHOP, 1_000));

        cooldowns.start(player, SHOP, 1_000, 500);
        cooldowns.forget(player);
        assertFalse(cooldowns.isRunning(player, SHOP, 1_100));
    }
}
