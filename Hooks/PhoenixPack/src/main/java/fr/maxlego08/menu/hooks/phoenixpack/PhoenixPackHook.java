package fr.maxlego08.menu.hooks.phoenixpack;

import fr.maxlego08.menu.api.annotation.AutoHook;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.common.hook.HookContext;
import fr.maxlego08.menu.common.hook.HookPhase;
import fr.maxlego08.menu.common.hook.PluginHook;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Adds PhoenixPack's glyph tag to the text engine, and refreshes cached texts when its content reloads.
 */
@AutoHook
@RequiresPlugin("PhoenixPack")
public class PhoenixPackHook implements PluginHook {

    @Override
    public @NotNull String getName() {
        return "PhoenixPack";
    }

    @Override
    public boolean isAvailable(@NotNull HookPhase phase) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("PhoenixPack");
        return phase == HookPhase.REGISTER && plugin != null && plugin.isEnabled();
    }

    @Override
    public void onRegister(@NotNull HookContext context) {
        new PhoenixPackTagResolverLoader(context.getPlugin(), context.getPlugin().getMetaUpdater());
    }
}
