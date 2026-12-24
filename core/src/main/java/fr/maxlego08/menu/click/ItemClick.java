package fr.maxlego08.menu.click;

import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A click of a player with an item in the hand, in the air or on a block.
 *
 * @param player the player
 * @param item   the item that clicked
 * @param hand   the hand holding it
 * @param action what Bukkit calls the click
 * @param type   the click as written in the files: sneaking makes it a {@code SHIFT_} one
 */
public record ItemClick(@NotNull Player player, @NotNull ItemStack item, @NotNull EquipmentSlot hand, @NotNull Action action, @NotNull ClickType type) {

    /**
     * @return the click of an event, or null when no item clicked
     */
    static @Nullable ItemClick of(@NotNull PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        EquipmentSlot hand = event.getHand();
        if (item == null || hand == null || event.getAction() == Action.PHYSICAL) return null;
        return new ItemClick(event.getPlayer(), item, hand, event.getAction(), type(event.getAction(), event.getPlayer().isSneaking()));
    }

    private static ClickType type(Action action, boolean sneaking) {
        if (action.isLeftClick()) return sneaking ? ClickType.SHIFT_LEFT : ClickType.LEFT;
        return sneaking ? ClickType.SHIFT_RIGHT : ClickType.RIGHT;
    }

    /**
     * @return true when the click is on a block, false when it is in the air
     */
    public boolean onBlock() {
        return this.action == Action.LEFT_CLICK_BLOCK || this.action == Action.RIGHT_CLICK_BLOCK;
    }
}
