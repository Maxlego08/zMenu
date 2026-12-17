package fr.maxlego08.menu.requirement;

import fr.maxlego08.menu.api.item.ItemVerification;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Matches the items of a player's storage slots (hotbar and main inventory) against a target item, the way the
 * {@code item} requirement and the {@code take-item} action compare them.
 */
public final class ItemMatcher {

    private ItemMatcher() {
    }

    public static @NotNull ItemVerification parseVerification(@Nullable String value) {
        if (value == null || value.isBlank()) return ItemVerification.SIMILAR;
        return ItemVerification.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    public static boolean matches(@Nullable ItemStack item, @NotNull ItemStack target, @NotNull ItemVerification verification, @Nullable String modelId) {
        if (item == null || item.isEmpty()) return false;
        return switch (verification) {
            case SIMILAR -> item.isSimilar(target);
            case MATERIAL -> item.getType() == target.getType();
            case MODELID -> {
                if (!item.hasItemMeta()) yield false;
                ItemMeta meta = item.getItemMeta();
                yield meta != null && meta.hasCustomModelData() && String.valueOf(meta.getCustomModelData()).equals(modelId);
            }
        };
    }

    /**
     * @return how many matching items the storage slots hold, stopping once {@code enough} is reached
     */
    public static int count(@NotNull PlayerInventory inventory, @NotNull ItemStack target, @NotNull ItemVerification verification, @Nullable String modelId, int enough) {
        int count = 0;
        for (ItemStack item : inventory.getStorageContents()) {
            if (matches(item, target, verification, modelId)) {
                count += item.getAmount();
                if (count >= enough) return count;
            }
        }
        return count;
    }

    /**
     * Removes {@code amount} matching items from the storage slots, only when they hold that many.
     *
     * @return true when the items were removed, false when nothing was removed
     */
    public static boolean take(@NotNull PlayerInventory inventory, @NotNull ItemStack target, @NotNull ItemVerification verification, @Nullable String modelId, int amount) {
        if (amount <= 0) return false;
        if (count(inventory, target, verification, modelId, amount) < amount) return false;

        ItemStack[] contents = inventory.getStorageContents();
        int remaining = amount;
        for (int slot = 0; slot < contents.length && remaining > 0; slot++) {
            ItemStack item = contents[slot];
            if (!matches(item, target, verification, modelId)) continue;
            int removed = Math.min(remaining, item.getAmount());
            remaining -= removed;
            if (removed == item.getAmount()) {
                contents[slot] = null;
            } else {
                item.setAmount(item.getAmount() - removed);
            }
        }
        inventory.setStorageContents(contents);
        return true;
    }
}
