package fr.maxlego08.menu.api.button;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * A button that spreads a list of elements over its slots and the pages of the menu; always permanent.
 */
public abstract class PaginateButton extends Button {

    /**
     * Returns the number of elements to paginate for a player, used to compute the number of pages.
     *
     * @param player the viewer
     * @return the number of elements
     */
    public abstract int getPaginationSize(@NotNull Player player);

    @Override
    @Contract(pure = true)
    public boolean hasSpecialRender() {
        return true;
    }

    @Override
    @Contract(pure = true)
    public boolean isPermanent() {
        return true;
    }
}
