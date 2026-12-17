package fr.maxlego08.menu.common.hook;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.packet.PacketManager;
import fr.maxlego08.menu.api.version.ClientVersionProvider;
import fr.maxlego08.menu.view.ViewFactory;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What zMenu gives to its {@link PluginHook}s.
 */
public interface HookContext {

    @NotNull MenuPlugin getPlugin();

    void setPacketManager(@Nullable PacketManager packetManager);

    void setBedrockManager(@Nullable BedrockService bedrockManager);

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

    /**
     * Registers how the view of a menu type is created, replacing zMenu's one for that type.
     *
     * @param factory the factory, keyed by the menu type it shows
     */
    void registerViewFactory(@NotNull ViewFactory factory);
}
