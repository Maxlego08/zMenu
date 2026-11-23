package fr.maxlego08.menu.hooks.protocolsupport;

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
 * Registers the ProtocolSupport client version provider, after ViaVersion's.
 */
@AutoHook
@RequiresPlugin("ProtocolSupport")
public class ProtocolSupportHook implements PluginHook {

    @Override
    public @NotNull String getName() {
        return "ProtocolSupport";
    }

    @Override
    public int getPriority() {
        return 10;
    }

    @Override
    public boolean isAvailable(@NotNull HookPhase phase) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("ProtocolSupport");
        return phase == HookPhase.CLIENT_VERSION && plugin != null && plugin.isEnabled();
    }

    @Override
    public void onClientVersion(@NotNull HookContext context) {
        Logger.info("ProtocolSupport detected, loading client version detection");
        context.registerClientVersionProvider(new ProtocolSupportClientVersionProvider());
    }
}
