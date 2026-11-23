package fr.maxlego08.menu.common.hook;

import fr.maxlego08.menu.api.BedrockManager;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.PacketManager;
import fr.maxlego08.menu.api.utils.version.ClientVersionProvider;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What zMenu gives to its {@link PluginHook}s.
 */
public interface HookContext {

    @NotNull MenuPlugin getPlugin();

    void setPacketManager(@Nullable PacketManager packetManager);

    void setBedrockManager(@Nullable BedrockManager bedrockManager);

    void registerClientVersionProvider(@NotNull ClientVersionProvider provider);

    /**
     * Registers a listener the way zMenu registers its own.
     *
     * @param listener the listener
     */
    void addListener(@NotNull Listener listener);

    /**
     * Registers a Bukkit service owned by zMenu, with the highest priority.
     */
    <T> void registerService(@NotNull Class<T> serviceClass, @NotNull T service);
}
