package fr.maxlego08.menu.hooks.bedrock;

import fr.maxlego08.menu.api.annotation.AutoHook;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.common.hook.HookContext;
import fr.maxlego08.menu.common.hook.HookPhase;
import fr.maxlego08.menu.common.hook.PluginHook;
import fr.maxlego08.menu.hooks.bedrock.listener.BedrockReplacementListener;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Loads the Bedrock inventory support when Floodgate is enabled: Bedrock players are detected and forms are sent through
 * its API, which Geyser alone does not provide.
 */
@AutoHook
public class BedrockHook implements PluginHook {

    @Override
    public @NotNull String getName() {
        return "Bedrock";
    }

    @Override
    public boolean isAvailable(@NotNull HookPhase phase) {
        return phase == HookPhase.LATE_ENABLE && isEnabled("floodgate");
    }

    private static boolean isEnabled(String name) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin(name);
        return plugin != null && plugin.isEnabled();
    }

    @Override
    public void onLateEnable(@NotNull HookContext context) {
        boolean loaded = false;
        try {
            Logger.info("Floodgate detected, loading Bedrock Inventory support");
            MenuPlugin plugin = context.getPlugin();
            ZBedrockManager bedrockManager = new ZBedrockManager(plugin);
            context.setBedrockManager(bedrockManager);
            context.addListener(bedrockManager);
            context.addListener(new BedrockReplacementListener(bedrockManager, plugin.getInventoryManager()));
            context.registerService(BedrockService.class, bedrockManager);
            loaded = true;
        } finally {
            if (!loaded) {
                context.setBedrockManager(null);
                Configuration.HAS_BEDROCK_INVENTORY_SUPPORT = false;
            }
        }
    }
}
