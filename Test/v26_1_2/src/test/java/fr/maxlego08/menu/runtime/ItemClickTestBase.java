package fr.maxlego08.menu.runtime;

import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Clicks with an item in the hand, as the server sends them.
 */
abstract class ItemClickTestBase extends MenuRuntimeTestBase {

    static PlayerInteractEvent event(Player player, Action action, @Nullable ItemStack item, @Nullable EquipmentSlot hand) {
        boolean block = action == Action.LEFT_CLICK_BLOCK || action == Action.RIGHT_CLICK_BLOCK || action == Action.PHYSICAL;
        Block clicked = block ? player.getWorld().getBlockAt(0, 0, 0) : null;
        return new PlayerInteractEvent(player, action, item, clicked, BlockFace.SOUTH, hand);
    }

    static PlayerInteractEvent click(Player player, Action action, @Nullable ItemStack item, EquipmentSlot hand) {
        PlayerInteractEvent event = event(player, action, item, hand);
        event.callEvent();
        return event;
    }

    static PlayerInteractEvent rightClick(Player player, @Nullable ItemStack item) {
        return click(player, Action.RIGHT_CLICK_AIR, item, EquipmentSlot.HAND);
    }

    /**
     * @return whether the item may still be used by the server, whatever the block clicked
     */
    static boolean isItemDenied(PlayerInteractEvent event) {
        return event.useItemInHand() == org.bukkit.event.Event.Result.DENY;
    }

    static String console() {
        StringBuilder console = new StringBuilder();
        for (String line = server.getConsoleSender().nextMessage(); line != null; line = server.getConsoleSender().nextMessage()) console.append(line).append('\n');
        return console.toString();
    }
}
