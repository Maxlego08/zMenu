package fr.maxlego08.menu.api.item.custom.mechanic;

import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Base Bukkit Listener for mechanics that must react to item giving events and other game hooks.
 * Subclass to intercept and customize item behavior in plugin mechanics.
 */
public abstract class MechanicListener implements Listener {

    /**
    * Called when an item with the mechanic is given to a player.
    * Return true to cancel the item giving, false to allow it.
     *
     * @param player the player receiving the item
     * @param item   the built item, already tagged with its id
     * @param itemId the custom item id
     * @return {@code true} to cancel the giving
     */
    public boolean onItemGive(@NotNull Player player, @NotNull ItemStack item,@NotNull String itemId) {
        return false;
    }
}
