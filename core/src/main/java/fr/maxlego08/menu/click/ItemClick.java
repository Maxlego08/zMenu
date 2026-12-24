package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.item.click.ClickFilter;
import fr.maxlego08.menu.api.item.click.ClickTarget;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A click of a player with an item in the hand.
 *
 * @param player the player
 * @param item   the item that clicked
 * @param hand   the hand holding it
 * @param target what was clicked: the air, a block or an entity
 * @param type   the click as written in the files: sneaking makes it a {@code SHIFT_} one
 */
public record ItemClick(@NotNull Player player, @NotNull ItemStack item, @NotNull EquipmentSlot hand, @NotNull ClickTarget target, @NotNull ClickType type) {

    /**
     * @return the click of an event, or null when no item clicked
     */
    static @Nullable ItemClick of(@NotNull PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        EquipmentSlot hand = event.getHand();
        Action action = event.getAction();
        if (item == null || hand == null || action == Action.PHYSICAL) return null;
        ClickTarget target = action == Action.LEFT_CLICK_AIR || action == Action.RIGHT_CLICK_AIR ? ClickTarget.AIR : ClickTarget.BLOCK;
        return new ItemClick(event.getPlayer(), item, hand, target, type(action.isLeftClick(), event.getPlayer()));
    }

    /**
     * @return the click of a player on an entity, or null when the hand is empty
     */
    static @Nullable ItemClick onEntity(@NotNull Player player, @NotNull EquipmentSlot hand, boolean left) {
        ItemStack item = player.getInventory().getItem(hand);
        return item.isEmpty() ? null : new ItemClick(player, item, hand, ClickTarget.ENTITY, type(left, player));
    }

    private static ClickType type(boolean left, Player player) {
        if (left) return player.isSneaking() ? ClickType.SHIFT_LEFT : ClickType.LEFT;
        return player.isSneaking() ? ClickType.SHIFT_RIGHT : ClickType.RIGHT;
    }

    /**
     * @return whether a filter counts this click
     */
    public boolean isAcceptedBy(@NotNull ClickFilter filter) {
        return filter.accepts(this.type, this.target, this.hand);
    }
}
