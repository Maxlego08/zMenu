package fr.maxlego08.menu.click;

import fr.maxlego08.menu.common.utils.ZUtils;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * One use taken from the item in a hand, that can be given back. The items of the player hold one use less in between,
 * and never more than before: an item that left the inventory meanwhile is not looked for, one with a single use is given.
 */
public final class SpentUse {

    /**
     * An item with a limited number of uses.
     */
    public interface Limited {

        /**
         * @return the uses of a new item
         */
        int maxUses();

        /**
         * @return whether this is such an item, used or not
         */
        boolean owns(@NotNull ItemStack itemStack);

        /**
         * @param itemStack the item
         * @param left      the uses to write on it, at least 1
         * @return a copy with these uses, in its text too
         */
        @NotNull ItemStack withUses(@NotNull Player player, @NotNull ItemStack itemStack, int left);
    }

    private final Limited limited;
    private final Player player;
    private final EquipmentSlot hand;
    private final ItemStack before;
    private final @Nullable ItemStack after;

    private SpentUse(Limited limited, Player player, EquipmentSlot hand, ItemStack before, @Nullable ItemStack after) {
        this.limited = limited;
        this.player = player;
        this.hand = hand;
        this.before = before;
        this.after = after;
    }

    /**
     * Takes one use from one item of the hand: the item goes with its last one. The others of a stack keep theirs, and move
     * to a free slot, or drop when there is none.
     *
     * @return the use, or null when the hand does not hold such an item any more: nothing changed
     */
    public static @Nullable SpentUse take(@NotNull Limited limited, @NotNull Player player, @NotNull EquipmentSlot hand) {
        PlayerInventory inventory = player.getInventory();
        ItemStack held = inventory.getItem(hand);
        if (held.isEmpty() || !limited.owns(held)) return null;

        ItemStack before = held.asOne();
        int left = ItemUses.left(before, limited.maxUses());
        ItemStack others = held.getAmount() == 1 ? null : held.asQuantity(held.getAmount() - 1);
        if (left <= 1) {
            inventory.setItem(hand, others);
            return new SpentUse(limited, player, hand, before, null);
        }
        ItemStack after = limited.withUses(player, before, left - 1);
        inventory.setItem(hand, after);
        if (others != null) ZUtils.give(player, others);
        return new SpentUse(limited, player, hand, before, after.clone());
    }

    /**
     * @return whether it was the last use of the item
     */
    public boolean isLast() {
        return this.after == null;
    }

    /**
     * Gives the use back to the item it was taken from.
     *
     * @param keep keeps an item for the player when it cannot be put in the inventory
     */
    void giveBack(@NotNull BiConsumer<Player, ItemStack> keep) {
        PlayerInventory inventory = this.player.getInventory();
        if (this.after == null) {
            if (!this.player.isDead() && inventory.getItem(this.hand).isEmpty()) inventory.setItem(this.hand, this.before);
            else this.add(this.before, keep);
            return;
        }
        if (inventory.getItem(this.hand).equals(this.after)) {
            inventory.setItem(this.hand, this.before);
            return;
        }
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item == null || !item.isSimilar(this.after)) continue;
            inventory.setItem(slot, item.getAmount() == 1 ? null : item.asQuantity(item.getAmount() - 1));
            this.add(this.before, keep);
            return;
        }
        this.add(this.limited.withUses(this.player, this.before, 1), keep);
    }

    /**
     * What a dead player holds is gone when they respawn, so the item is kept for later.
     */
    private void add(ItemStack itemStack, BiConsumer<Player, ItemStack> keep) {
        if (this.player.isDead()) {
            keep.accept(this.player, itemStack);
            return;
        }
        this.player.getInventory().addItem(itemStack).values().forEach(leftover -> keep.accept(this.player, leftover));
    }
}
