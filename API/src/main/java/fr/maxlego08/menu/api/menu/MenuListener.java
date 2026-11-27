package fr.maxlego08.menu.api.menu;

import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.PlacedItem;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import org.bukkit.entity.Player;

public interface MenuListener {

    default boolean addItem(MenuView baseInventory, boolean inPlayerInventory, PlacedItem itemButton, boolean enableAntiDupe){
        return false;
    }

    /**
     * Called when the item of a button already placed is replaced after the inventory has been opened,
     * for example once a player head texture has been loaded.
     *
     * @return true if the listener displayed the item itself and the default placement must be skipped
     */
    default boolean updateItem(MenuView baseInventory, boolean inPlayerInventory, PlacedItem itemButton) {
        return false;
    }

    default void onInventoryPreOpen(Player player, MenuView baseInventory, MenuOpenRequest request){

    }

    default void onInventoryPostOpen(Player player, MenuView baseInventory){

    }

    default void onInventoryClose(Player player, MenuView baseInventory){

    }

    default void onButtonClick(Player player, PlacedItem button){

    }

    default void onInventorySwitch(Player player, MenuView oldInventoryEngine, MenuView newInventoryEngine) {

    }
}
