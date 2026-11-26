package fr.maxlego08.menu.nms.v1_21_R3;

import fr.maxlego08.menu.api.annotation.AutoHook;
import fr.maxlego08.menu.api.menu.option.EnumInventory;
import fr.maxlego08.menu.common.hook.HookContext;
import fr.maxlego08.menu.common.hook.HookPhase;
import fr.maxlego08.menu.common.hook.PluginHook;
import fr.maxlego08.menu.nms.v1_21_R3.inventory.inventories.AnvilInventoryDefault;
import fr.maxlego08.menu.nms.v1_21_R3.network.ConfigurationResourcePackListener;
import fr.maxlego08.menu.nms.v1_21_R3.network.NMSMenuPacketListener;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;

/**
 * Installs the packet listeners and the anvil inventory engine, which need the server internals; not run on MockBukkit.
 */
@AutoHook
public class NMSHook implements PluginHook {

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
        return phase == HookPhase.ENABLE || phase == HookPhase.LATE_ENABLE || phase == HookPhase.DISABLE;
    }

    @Override
    public void onEnable(@NotNull HookContext context) {
        if (context.getPlugin().isMockBukkitServer()) return;
        NMSMenuPacketListener.init(context.getPlugin());
        ConfigurationResourcePackListener.register(context.getPlugin());
    }

    @Override
    public void onLateEnable(@NotNull HookContext context) {
        if (context.getPlugin().isMockBukkitServer()) return;
        context.registerInventory(EnumInventory.INVENTORY_DEFAULT.getId(), InventoryType.ANVIL, new AnvilInventoryDefault());
    }

    @Override
    public void onDisable(@NotNull HookContext context) {
        if (context.getPlugin().isMockBukkitServer()) return;
        NMSMenuPacketListener nmsMenuPacketListener = NMSMenuPacketListener.get();
        if (nmsMenuPacketListener != null) {
            nmsMenuPacketListener.shutdown();
        }
        ConfigurationResourcePackListener.unregister();
    }
}
