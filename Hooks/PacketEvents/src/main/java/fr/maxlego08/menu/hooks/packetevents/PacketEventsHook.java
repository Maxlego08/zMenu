package fr.maxlego08.menu.hooks.packetevents;

import fr.maxlego08.menu.api.annotation.AutoHook;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.packet.PacketManager;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.common.hook.HookContext;
import fr.maxlego08.menu.common.hook.HookPhase;
import fr.maxlego08.menu.common.hook.PluginHook;
import fr.maxlego08.menu.hooks.packetevents.loader.PacketEventChangeTitleNameLoader;
import fr.maxlego08.menu.hooks.packetevents.loader.PacketEventTitleAnimationLoader;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

/**
 * Creates the PacketEvents packet manager when PacketEvents is present, and drops it when it fails or is not ready
 * once enabled; the later phases only run while it is kept.
 */
@AutoHook
@RequiresPlugin("packetevents")
public class PacketEventsHook implements PluginHook {

    private PacketManager packetManager;

    @Override
    public @NotNull String getName() {
        return "packetevents";
    }

    @Override
    public int getPriority() {
        return 10;
    }

    @Override
    public boolean isAvailable(@NotNull HookPhase phase) {
        if (phase == HookPhase.LOAD) return Bukkit.getPluginManager().getPlugin("packetevents") != null;
        return this.packetManager != null && phase != HookPhase.CLIENT_VERSION && phase != HookPhase.LATE_ENABLE;
    }

    @Override
    public void onLoad(@NotNull HookContext context) {
        PacketManager manager = new PacketUtils(context.getPlugin());
        manager.onLoad();
        this.packetManager = manager;
        context.setPacketManager(manager);
    }

    @Override
    public void onEnable(@NotNull HookContext context) {
        boolean ready = false;
        try {
            this.packetManager.onEnable();
            ready = this.packetManager.isReady();
        } finally {
            if (!ready) {
                this.packetManager = null;
                context.setPacketManager(null);
            }
        }
    }

    @Override
    public void onRegister(@NotNull HookContext context) {
        context.getPlugin().getInventoryManager().getRegistries().writable(Registries.TITLE_ANIMATION).register(context.getPlugin(), new PacketEventTitleAnimationLoader());
        PacketEventChangeTitleNameLoader loader = new PacketEventChangeTitleNameLoader(this.packetManager);
        context.getPlugin().getInventoryManager().getRegistries().writable(Registries.ACTION).register(context.getPlugin(), loader, loader.aliases());
    }

    @Override
    public void onPostEnable(@NotNull HookContext context) {
        this.packetManager.onPostEnable();
    }

    @Override
    public void onDisable(@NotNull HookContext context) {
        this.packetManager.onDisable();
    }
}
