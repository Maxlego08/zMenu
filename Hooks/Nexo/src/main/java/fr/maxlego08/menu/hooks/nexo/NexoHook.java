package fr.maxlego08.menu.hooks.nexo;

import fr.maxlego08.menu.api.annotations.AutoHook;
import fr.maxlego08.menu.api.annotations.RequiresPlugin;
import fr.maxlego08.menu.common.hook.HookContext;
import fr.maxlego08.menu.common.hook.HookPhase;
import fr.maxlego08.menu.common.hook.PluginHook;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Adds Nexo's glyph tags to the text engine once Nexo has loaded its items.
 */
@AutoHook
@RequiresPlugin("Nexo")
public class NexoHook implements PluginHook {

    @Override
    public @NotNull String getName() {
        return "Nexo";
    }

    @Override
    public boolean isAvailable(@NotNull HookPhase phase) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("Nexo");
        return phase == HookPhase.REGISTER && plugin != null && plugin.isEnabled();
    }

    @Override
    public void onRegister(@NotNull HookContext context) {
        new NexoTagResolverLoader(context.getPlugin(), context.getPlugin().getMetaUpdater());
    }
}
