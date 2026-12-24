package fr.maxlego08.menu.click;

import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The hidden tag of an item that opens a menu: the key of the menu, in the persistent data of the item. A tagged item is
 * recognised whatever its name and lore became.
 */
final class OpenItemTag {

    static final NamespacedKey KEY = new NamespacedKey("zmenu", "open-item");

    private OpenItemTag() {
    }

    /**
     * @return the key of the menu, or null when the item has no tag, or one that is not a text
     */
    static @Nullable String read(@NotNull ItemStack itemStack) {
        try {
            return itemStack.getPersistentDataContainer().get(KEY, PersistentDataType.STRING);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    /**
     * @return a copy of the item with the tag of the menu
     */
    static @NotNull ItemStack tagged(@NotNull ItemStack itemStack, @NotNull Key menu) {
        ItemStack copy = itemStack.clone();
        copy.editPersistentDataContainer(container -> container.set(KEY, PersistentDataType.STRING, menu.asString()));
        return copy;
    }

    /**
     * @return a copy of the item without the tag, the cooldown group and the uses left, equal to the item before it was tagged
     */
    static @NotNull ItemStack untagged(@NotNull ItemStack itemStack) {
        ItemStack copy = itemStack.clone();
        copy.editPersistentDataContainer(container -> container.remove(KEY));
        CooldownGroup.remove(copy);
        ItemUses.remove(copy);
        return copy;
    }
}
