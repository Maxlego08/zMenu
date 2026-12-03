package fr.maxlego08.menu.inventory.hidden;

import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.PlacedItem;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Feeds a {@link HiddenInventory} from the menu events: the buttons and animations of the player inventory of a menu
 * using its mode are shown with packets over the hidden slots, the real items stay on the server.
 */
public class HiddenInventoryBridge implements MenuListener {

    private final HiddenInventory<?> hiddenInventory;
    private final ClearInventoryMode mode;

    public HiddenInventoryBridge(@NotNull HiddenInventory<?> hiddenInventory, @NotNull ClearInventoryMode mode) {
        this.hiddenInventory = hiddenInventory;
        this.mode = mode;
    }

    /**
     * @return whether a menu using this clear inventory mode hides the player inventory
     */
    public boolean uses(@NotNull ClearInventoryMode clearInventoryMode) {
        return this.mode.key().equals(clearInventoryMode.key());
    }

    /**
     * @return whether the view hides the player inventory with this mode
     */
    public boolean uses(@NotNull MenuView view) {
        return this.uses(view.getClearInventoryMode());
    }

    @Override
    public boolean onPlaceItem(@NotNull MenuView view, @NotNull PlacedItem item, boolean antiDupe) {
        Player player = view.getPlayer();
        if (player == null || !item.isInPlayerInventory() || !this.uses(view)) return false;
        this.hiddenInventory.showLater(player, item.getSlot(), item.getDisplayItem());
        return true;
    }

    @Override
    public boolean onUpdateItem(@NotNull MenuView view, @NotNull PlacedItem item) {
        Player player = view.getPlayer();
        if (player == null || !item.isInPlayerInventory() || !this.uses(view)) return false;
        this.hiddenInventory.update(player, item.getSlot(), item.getDisplayItem());
        return true;
    }

    @Override
    public boolean onAnimatePlayerSlot(@NotNull MenuView view, int slot, @Nullable ItemStack itemStack) {
        Player player = view.getPlayer();
        if (player == null || !this.uses(view)) return false;
        this.hiddenInventory.update(player, slot, itemStack);
        return true;
    }

    @Override
    public void onPreOpen(@NotNull MenuView view, @NotNull MenuOpenRequest request) {
        boolean hides = request.menu() instanceof ContainerMenu container && this.uses(container.getClearInventoryMode());
        this.hiddenInventory.onMenuPreOpen(request.player(), hides);
    }

    @Override
    public void onOpened(@NotNull MenuView view) {
        Player player = view.getPlayer();
        if (player != null) this.hiddenInventory.onMenuPostOpen(player);
    }

    @Override
    public void onButtonClick(@NotNull MenuView view, @NotNull PlacedItem item) {
        Player player = view.getPlayer();
        if (player == null || !item.isInPlayerInventory() || !this.uses(item.getBaseInventory())) return;
        this.hiddenInventory.showNow(player, item.getSlot(), item.getDisplayItem());
    }
}
