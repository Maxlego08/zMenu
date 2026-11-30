package fr.maxlego08.menu.hooks.packetevents;

import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.menu.view.PlacedItem;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.hooks.packetevents.feature.PacketClearInventoryMode;
import fr.maxlego08.menu.hooks.packetevents.feature.ClickLimiterFeature;
import fr.maxlego08.menu.hooks.packetevents.feature.HiddenInventoryFeature;
import fr.maxlego08.menu.hooks.packetevents.feature.TitleAnimationFeature;
import fr.maxlego08.menu.hooks.packetevents.session.PacketSessionStore;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The only inventory listener of the packetevents hook. Feeds the packet features from menu events.
 */
public class PacketInventoryBridge implements MenuListener {

    private final PacketSessionStore sessions;
    private final HiddenInventoryFeature hiddenInventoryFeature;
    private final ClickLimiterFeature clickLimiterFeature;
    private final TitleAnimationFeature titleAnimationFeature;

    public PacketInventoryBridge(PacketSessionStore sessions, HiddenInventoryFeature hiddenInventoryFeature, ClickLimiterFeature clickLimiterFeature,
                                 TitleAnimationFeature titleAnimationFeature) {
        this.sessions = sessions;
        this.hiddenInventoryFeature = hiddenInventoryFeature;
        this.clickLimiterFeature = clickLimiterFeature;
        this.titleAnimationFeature = titleAnimationFeature;
    }

    @Override
    public boolean onPlaceItem(@NotNull MenuView baseInventory, @NotNull PlacedItem itemButton, boolean enableAntiDupe) {
        Player player = baseInventory.getPlayer();
        if (PacketClearInventoryMode.isUsedBy(baseInventory) && itemButton.isInPlayerInventory() && player != null) {
            this.hiddenInventoryFeature.showLater(player, itemButton.getSlot(), itemButton.getDisplayItem());
            return true;
        }
        return false;
    }

    @Override
    public boolean onUpdateItem(@NotNull MenuView baseInventory, @NotNull PlacedItem itemButton) {
        Player player = baseInventory.getPlayer();
        if (PacketClearInventoryMode.isUsedBy(baseInventory) && itemButton.isInPlayerInventory() && player != null) {
            this.hiddenInventoryFeature.update(player, itemButton.getSlot(), itemButton.getDisplayItem());
            return true;
        }
        return false;
    }

    /**
     * Animations over the player inventory of a menu that hides it: drawn with packets over the hidden slot, the real
     * item stays on the server.
     */
    @Override
    public boolean onAnimatePlayerSlot(@NotNull MenuView view, int slot, @Nullable ItemStack itemStack) {
        Player player = view.getPlayer();
        if (player == null || !PacketClearInventoryMode.isUsedBy(view)) return false;
        this.hiddenInventoryFeature.update(player, slot, itemStack == null ? new ItemStack(Material.AIR) : itemStack);
        return true;
    }

    @Override
    public void onPreOpen(@NotNull MenuView baseInventory, @NotNull MenuOpenRequest request) {
        Player player = request.player();
        ContainerMenu container = request.menu() instanceof ContainerMenu containerInventory ? containerInventory : null;
        TitleAnimation titleAnimation = container == null ? null : container.getTitleAnimation();
        this.hiddenInventoryFeature.onMenuPreOpen(player, container != null && container.getClearInventoryMode() instanceof PacketClearInventoryMode);
        this.titleAnimationFeature.onMenuPreOpen(this.sessions.getOrCreate(player.getUniqueId()), titleAnimation);
    }

    @Override
    public void onOpened(@NotNull MenuView baseInventory) {
        Player player = baseInventory.getPlayer();
        this.hiddenInventoryFeature.onMenuPostOpen(player);
        this.clickLimiterFeature.onMenuOpened(this.sessions.getOrCreate(player.getUniqueId()), baseInventory.isClickLimiterEnabled());
    }

    @Override
    public void onClose(@NotNull MenuView baseInventory, @NotNull CloseReason reason) {
        if (!reason.leavesTheMenus()) return;
        Player player = baseInventory.getPlayer();
        var session = this.sessions.get(player.getUniqueId());
        if (session != null) {
            this.clickLimiterFeature.onMenuClosed(session);
        }
    }

    @Override
    public void onButtonClick(@NotNull MenuView view, @NotNull PlacedItem button) {
        Player player = view.getPlayer();
        if (button.isInPlayerInventory() && PacketClearInventoryMode.isUsedBy(button.getBaseInventory())) {
            this.hiddenInventoryFeature.showNow(player, button.getSlot(), button.getDisplayItem());
        }
    }
}
