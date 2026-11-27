package fr.maxlego08.menu.inventory;

import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.api.menu.option.EnumInventory;
import org.jetbrains.annotations.NotNull;

/**
 * Creates the view of a menu for a player.
 */
public interface VInvManager {

    /**
     * Creates and opens the view of a request.
     *
     * @param enumInventory the kind of view
     * @param request       what to open, after the open event
     * @return what came of it
     */
    @NotNull OpenResult createInventory(@NotNull EnumInventory enumInventory, @NotNull MenuOpenRequest request);

    /**
     * Creates and opens the view of a request.
     *
     * @param id      the kind of view
     * @param request what to open, after the open event
     * @return what came of it
     */
    @NotNull OpenResult createInventory(int id, @NotNull MenuOpenRequest request);
}
