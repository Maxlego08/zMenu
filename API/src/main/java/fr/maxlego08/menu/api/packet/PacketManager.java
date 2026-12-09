package fr.maxlego08.menu.api.packet;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Sends packets through a packet library hook, following zMenu's startup phases.
 */
public interface PacketManager {

    /**
     * Called when zMenu loads.
     */
    void onLoad();

    /**
     * Called when zMenu enables.
     */
    void onEnable();

    /**
     * Tells whether the packet library is ready to send packets.
     *
     * @return true when ready (the default)
     */
    default boolean isReady() {
        return true;
    }

    /**
     * Called once zMenu has finished enabling.
     */
    void onPostEnable();

    /**
     * Called when zMenu disables.
     */
    void onDisable();

    /**
     * Changes the title of the inventory the player has open, without opening it again.
     *
     * @param player the player
     * @param title  the new title
     */
    void editInventoryTitleName(@NotNull Player player, @NotNull Component title);

    /**
     * Changes the title of the inventory the player has open, without opening it again.
     *
     * @param player the player
     * @param title  the new title, as legacy text
     */
    void editInventoryTitleName(@NotNull Player player, @NotNull String title);
}
