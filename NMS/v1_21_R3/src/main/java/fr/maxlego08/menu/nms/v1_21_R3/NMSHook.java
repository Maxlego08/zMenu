package fr.maxlego08.menu.nms.v1_21_R3;

import fr.maxlego08.menu.api.annotation.AutoHook;
import fr.maxlego08.menu.inventory.zinv.ZMenuType;
import fr.maxlego08.menu.view.ViewFactory;
import fr.maxlego08.menu.common.hook.HookContext;
import fr.maxlego08.menu.common.hook.HookPhase;
import fr.maxlego08.menu.common.hook.PluginHook;
import fr.maxlego08.menu.nms.v1_21_R3.inventory.hidden.NmsHiddenInventorySupport;
import fr.maxlego08.menu.nms.v1_21_R3.inventory.inventories.NmsAnvilMenuView;
import fr.maxlego08.menu.nms.v1_21_R3.network.ConfigurationResourcePackListener;
import fr.maxlego08.menu.nms.v1_21_R3.network.NMSMenuPacketListener;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;

/**
 * Installs the packet listeners, the anvil inventory engine and {@code clear-inventory-type: nms}, which need the
 * server internals; not run on MockBukkit.
 */
@AutoHook
public class NMSHook implements PluginHook {

    private NmsHiddenInventorySupport hiddenInventory;

    @Override
    public @NotNull String getName() {
        return "NMS";
    }

    @Override
    public int getPriority() {
        return Integer.MIN_VALUE;
    }

    @Override
    public boolean isAvailable(@NotNull HookPhase phase) {
        return phase == HookPhase.ENABLE || phase == HookPhase.LATE_ENABLE || phase == HookPhase.POST_ENABLE || phase == HookPhase.DISABLE;
    }

    @Override
    public void onEnable(@NotNull HookContext context) {
        if (context.getPlugin().isMockBukkitServer()) return;
        NMSMenuPacketListener.init(context.getPlugin());
        ConfigurationResourcePackListener.register(context.getPlugin());
        try {
            this.hiddenInventory = NmsHiddenInventorySupport.install(context.getPlugin(), NMSMenuPacketListener.get());
        } catch (RuntimeException | LinkageError exception) {
            this.hiddenInventory = null;
            Logger.error("clear-inventory-type: nms could not be installed, menus using it take the items out instead.", exception);
        }
    }

    @Override
    public void onLateEnable(@NotNull HookContext context) {
        if (context.getPlugin().isMockBukkitServer()) return;
        context.registerViewFactory(new ViewFactory(ZMenuType.defaultKey(InventoryType.ANVIL), NmsAnvilMenuView::new));
    }

    @Override
    public void onPostEnable(@NotNull HookContext context) {
        if (this.hiddenInventory != null) this.hiddenInventory.registerMenuListener();
    }

    @Override
    public void onDisable(@NotNull HookContext context) {
        if (context.getPlugin().isMockBukkitServer()) return;
        if (this.hiddenInventory != null) {
            this.hiddenInventory.uninstall();
            this.hiddenInventory = null;
        }
        NMSMenuPacketListener nmsMenuPacketListener = NMSMenuPacketListener.find();
        if (nmsMenuPacketListener != null) {
            nmsMenuPacketListener.shutdown();
        }
        ConfigurationResourcePackListener.unregister();
    }
}
