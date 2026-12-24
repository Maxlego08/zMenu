package fr.maxlego08.menu.click;

import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.components.UseCooldownComponent;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CooldownGroupTest {

    private static final Key MENU = Key.key("zmenu", "folder/shop");
    private static final NamespacedKey OWN = new NamespacedKey("shop", "tickets");

    @BeforeEach
    void start() {
        MockBukkit.mock();
    }

    @AfterEach
    void stop() {
        MockBukkit.unmock();
    }

    private static ItemStack item(float seconds, @Nullable NamespacedKey group) {
        ItemStack item = new ItemStack(Material.PAPER);
        item.editMeta(meta -> {
            UseCooldownComponent cooldown = meta.getUseCooldown();
            cooldown.setCooldownSeconds(seconds);
            cooldown.setCooldownGroup(group);
            meta.setUseCooldown(cooldown);
        });
        return item;
    }

    private static UseCooldownComponent cooldown(ItemStack item) {
        return item.getItemMeta().getUseCooldown();
    }

    @Test
    void anItemWithoutACooldownIsTheSameAgainOnceRemoved() {
        ItemStack item = new ItemStack(Material.PAPER);
        assertFalse(CooldownGroup.isSet(item));
        CooldownGroup.set(item, MENU);
        assertTrue(CooldownGroup.isSet(item));
        assertEquals("zmenu:open-item/zmenu/folder/shop", cooldown(item).getCooldownGroup().toString());
        CooldownGroup.remove(item);
        assertEquals(new ItemStack(Material.PAPER), item);
    }

    @Test
    void theSecondsOfTheOwnerAreKept() {
        ItemStack item = item(3, null);
        assertFalse(CooldownGroup.isSet(item));
        CooldownGroup.set(item, MENU);
        assertTrue(CooldownGroup.isSet(item));
        assertEquals(3, cooldown(item).getCooldownSeconds());
        CooldownGroup.remove(item);
        assertEquals(item(3, null), item);
    }

    @Test
    void theGroupOfTheOwnerIsKept() {
        ItemStack item = item(3, OWN);
        CooldownGroup.set(item, MENU);
        assertEquals(item(3, OWN), item);
        CooldownGroup.remove(item);
        assertEquals(item(3, OWN), item);
    }
}
