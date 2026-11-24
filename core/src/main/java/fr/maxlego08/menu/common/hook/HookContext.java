package fr.maxlego08.menu.common.hook;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.packet.PacketManager;
import fr.maxlego08.menu.api.version.ClientVersionProvider;
import fr.maxlego08.menu.inventory.VInventory;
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
     * Registers the inventory engine used for the menus of the given id and Bukkit inventory type.
     *
     * @param id        the inventory id, see {@link fr.maxlego08.menu.api.menu.option.EnumInventory}
     * @param type      the Bukkit inventory type
     * @param inventory the inventory engine
     */
    void registerInventory(int id, @NotNull InventoryType type, @NotNull VInventory inventory);
}
