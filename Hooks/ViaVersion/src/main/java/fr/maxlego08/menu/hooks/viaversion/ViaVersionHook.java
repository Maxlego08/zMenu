package fr.maxlego08.menu.hooks.viaversion;

import fr.maxlego08.menu.api.annotations.AutoHook;
import fr.maxlego08.menu.api.annotations.RequiresPlugin;
import fr.maxlego08.menu.common.hook.HookContext;
import fr.maxlego08.menu.common.hook.HookPhase;
import fr.maxlego08.menu.common.hook.PluginHook;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Registers the ViaVersion client version provider. Translation plugins are asked before Paper because they rewrite
 * the handshake protocol number Paper reads, so it runs before ProtocolSupport.
 */
@AutoHook
@RequiresPlugin("ViaVersion")
public class ViaVersionHook implements PluginHook {

    @Override
    public @NotNull String getName() {
        return "ViaVersion";
    }

    @Override
    public int getPriority() {
        return 0;
    }

    @Override
    public boolean isAvailable(@NotNull HookPhase phase) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("ViaVersion");
        return phase == HookPhase.CLIENT_VERSION && plugin != null && plugin.isEnabled();
    }

    @Override
    public void onClientVersion(@NotNull HookContext context) {
        Logger.info("ViaVersion detected, loading client version detection");
        context.registerClientVersionProvider(new ViaVersionClientVersionProvider());
    }
}
