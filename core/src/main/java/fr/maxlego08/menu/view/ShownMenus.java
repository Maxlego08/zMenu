package fr.maxlego08.menu.view;

import fr.maxlego08.menu.api.menu.view.MenuView;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the zMenu view behind an inventory without reading the world.
 *
 * <p>{@link Inventory#getHolder()} on a chest, a barrel or any other container builds a snapshot of its block: it
 * copies the content at each call, and on Folia throws when the block belongs to another region, as when another
 * plugin opens its menu from the wrong thread and so closes the container. A container has a location, a menu never
 * does, so the holder is asked only for an inventory without one.</p>
 */
public final class ShownMenus {

    private ShownMenus() {
    }

    /**
     * @param inventory an inventory, or {@code null}
     * @return the zMenu view the inventory belongs to, or {@code null}
     */
    public static @Nullable MenuView of(@Nullable Inventory inventory) {
        if (inventory == null || inventory.getLocation() != null) return null;
        return inventory.getHolder() instanceof MenuView view ? view : null;
    }

    /**
     * @param player a player, on their own thread
     * @return the zMenu view the player has open, or {@code null}
     */
    public static @Nullable MenuView of(@NotNull Player player) {
        return of(player.getOpenInventory().getTopInventory());
    }
}
