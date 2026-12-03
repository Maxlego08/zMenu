package fr.maxlego08.menu.hooks.packetevents;

import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.hooks.packetevents.feature.ClickLimiterFeature;
import fr.maxlego08.menu.hooks.packetevents.feature.HiddenInventoryFeature;
import fr.maxlego08.menu.hooks.packetevents.feature.PacketClearInventoryMode;
import fr.maxlego08.menu.hooks.packetevents.feature.TitleAnimationFeature;
import fr.maxlego08.menu.hooks.packetevents.session.PacketSessionStore;
import fr.maxlego08.menu.inventory.hidden.HiddenInventoryBridge;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * The only inventory listener of the packetevents hook. Feeds the packet features from menu events; the hidden
 * inventory part is the shared {@link HiddenInventoryBridge}.
 */
public class PacketInventoryBridge extends HiddenInventoryBridge {

    private final PacketSessionStore sessions;
    private final ClickLimiterFeature clickLimiterFeature;
    private final TitleAnimationFeature titleAnimationFeature;

    public PacketInventoryBridge(PacketSessionStore sessions, HiddenInventoryFeature hiddenInventoryFeature, PacketClearInventoryMode mode,
                                 ClickLimiterFeature clickLimiterFeature, TitleAnimationFeature titleAnimationFeature) {
        super(hiddenInventoryFeature, mode);
        this.sessions = sessions;
        this.clickLimiterFeature = clickLimiterFeature;
        this.titleAnimationFeature = titleAnimationFeature;
    }

    @Override
    public void onPreOpen(@NotNull MenuView baseInventory, @NotNull MenuOpenRequest request) {
        super.onPreOpen(baseInventory, request);
        Player player = request.player();
        TitleAnimation titleAnimation = request.menu() instanceof ContainerMenu container ? container.getTitleAnimation() : null;
        this.titleAnimationFeature.onMenuPreOpen(this.sessions.getOrCreate(player.getUniqueId()), titleAnimation);
    }

    @Override
    public void onOpened(@NotNull MenuView baseInventory) {
        super.onOpened(baseInventory);
        Player player = baseInventory.getPlayer();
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
}
