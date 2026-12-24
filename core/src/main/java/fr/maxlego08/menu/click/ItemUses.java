package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The number of uses left on an item with {@code uses}, in its persistent data. An item never used has none written: it
 * still goes in one stack with the others, and follows the {@code uses} of the file.
 */
public final class ItemUses {

    static final NamespacedKey KEY = new NamespacedKey("zmenu", "uses-left");

    private ItemUses() {
    }

    private static @Nullable Integer written(ItemStack itemStack) {
        try {
            return itemStack.getPersistentDataContainer().get(KEY, PersistentDataType.INTEGER);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    /**
     * @param max the uses of a new item
     * @return the uses left, from 1 to {@code max}, or 0 when {@code max} is 0: no limit
     */
    public static int left(@NotNull ItemStack itemStack, int max) {
        Integer written = written(itemStack);
        return written == null ? max : Math.min(max, Math.max(1, written));
    }

    /**
     * @return whether the item was used at least once
     */
    static boolean isUsed(@NotNull ItemStack itemStack) {
        return written(itemStack) != null;
    }

    /**
     * Writes the uses left on an item, or nothing when it has them all.
     */
    public static void set(@NotNull ItemStack itemStack, int left, int max) {
        itemStack.editPersistentDataContainer(container -> {
            if (left >= max) container.remove(KEY);
            else container.set(KEY, PersistentDataType.INTEGER, left);
        });
    }

    static void remove(@NotNull ItemStack itemStack) {
        itemStack.editPersistentDataContainer(container -> container.remove(KEY));
    }

    /**
     * Writes on an item built again what was written on the one it replaces, so it is not a new one.
     */
    public static void copy(@NotNull ItemStack from, @NotNull ItemStack to) {
        Integer written = written(from);
        if (written != null) to.editPersistentDataContainer(container -> container.set(KEY, PersistentDataType.INTEGER, written));
    }

    /**
     * @return what the name and the lore of the item read: {@code %uses%} and {@code %max-uses%}, nothing without a limit
     */
    public static @NotNull Placeholders placeholders(int left, int max) {
        Placeholders placeholders = new Placeholders();
        return max > 0 ? placeholders.withNumber("uses", left).withNumber("max-uses", max) : placeholders;
    }
}
