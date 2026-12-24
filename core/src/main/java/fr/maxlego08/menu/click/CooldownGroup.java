package fr.maxlego08.menu.click;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.UseCooldownComponent;
import org.jetbrains.annotations.NotNull;

/**
 * The cooldown group of the items that open a menu with {@code show-cooldown}. The game greys every item of a group, and
 * the group of an item without one is its material: with their own, the other items of the player stay as they are.
 */
final class CooldownGroup {

    private static final String PREFIX = "open-item/";
    /**
     * The game needs a time above zero, and starts it itself when a {@code usable} item is eaten: one tick, not seen.
     */
    private static final float SHORTEST_SECONDS = 0.05f;

    private CooldownGroup() {
    }

    private static NamespacedKey of(String menu) {
        return new NamespacedKey("zmenu", PREFIX + menu.replace(':', '/'));
    }

    /**
     * @return whether the item has a group, of zMenu or not
     */
    static boolean isSet(@NotNull ItemStack itemStack) {
        return itemStack.hasItemMeta() && isSet(itemStack.getItemMeta());
    }

    private static boolean isSet(ItemMeta meta) {
        return meta.hasUseCooldown() && meta.getUseCooldown().getCooldownGroup() != null;
    }

    /**
     * Gives the item the group of the menu, unless the server owner set one.
     *
     * @param menu the name of the menu, see {@link OpenItemMenus#id}
     */
    static void set(@NotNull ItemStack itemStack, @NotNull String menu) {
        itemStack.editMeta(meta -> {
            if (isSet(meta)) return;
            boolean hasSeconds = meta.hasUseCooldown();
            UseCooldownComponent cooldown = meta.getUseCooldown();
            if (!hasSeconds) cooldown.setCooldownSeconds(SHORTEST_SECONDS);
            cooldown.setCooldownGroup(of(menu));
            meta.setUseCooldown(cooldown);
        });
    }

    /**
     * Takes back what {@link #set} did.
     */
    static void remove(@NotNull ItemStack itemStack) {
        if (!isSet(itemStack)) return;
        itemStack.editMeta(meta -> {
            UseCooldownComponent cooldown = meta.getUseCooldown();
            NamespacedKey group = cooldown.getCooldownGroup();
            if (!group.getNamespace().equals("zmenu") || !group.getKey().startsWith(PREFIX)) return;
            cooldown.setCooldownGroup(null);
            meta.setUseCooldown(cooldown.getCooldownSeconds() == SHORTEST_SECONDS ? null : cooldown);
        });
    }
}
