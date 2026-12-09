package fr.maxlego08.menu.nms.v1_21_R3.inventory.hidden;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.inventory.hidden.HiddenInventoryBridge;
import fr.maxlego08.menu.nms.v1_21_R3.network.NMSMenuPacketListener;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.world.item.ItemStack;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Installs {@code clear-inventory-type: nms}: the mode, the packet rewriting and the menu listener.
 */
public final class NmsHiddenInventorySupport implements Listener {

    private final MenuPlugin plugin;
    private final NMSMenuPacketListener packetListener;
    private final NmsHiddenInventory hiddenInventory;
    private final HiddenInventoryRewrite rewrite;
    private final HiddenInventoryBridge bridge;

    private NmsHiddenInventorySupport(MenuPlugin plugin, NMSMenuPacketListener packetListener, NmsHiddenInventory hiddenInventory,
                                      HiddenInventoryRewrite rewrite, HiddenInventoryBridge bridge) {
        this.plugin = plugin;
        this.packetListener = packetListener;
        this.hiddenInventory = hiddenInventory;
        this.rewrite = rewrite;
        this.bridge = bridge;
    }

    /**
     * Registers {@code zmenu:nms} and starts rewriting packets. Before the menus are loaded.
     *
     * @return the installed support, or null when this server's packets are not supported: the mode is then not
     * registered, and menus naming it take the items out instead ({@code default})
     */
    public static @Nullable NmsHiddenInventorySupport install(@NotNull MenuPlugin plugin, @NotNull NMSMenuPacketListener packetListener) {
        ContentPacketAccess<ClientboundContainerSetContentPacket, ItemStack> contentAccess = ContentPacketAccess.forServer();
        if (contentAccess == null) {
            Logger.info("clear-inventory-type: nms is not available on " + Bukkit.getMinecraftVersion()
                    + ": the inventory content packet has an unknown shape. Menus using it take the items out instead.", Logger.LogType.WARNING);
            return null;
        }

        NmsHiddenInventory hiddenInventory = new NmsHiddenInventory(plugin, packetListener);
        NmsClearInventoryMode mode = new NmsClearInventoryMode(hiddenInventory);
        HiddenInventoryRewrite rewrite = new HiddenInventoryRewrite(hiddenInventory, contentAccess);
        NmsHiddenInventorySupport support = new NmsHiddenInventorySupport(plugin, packetListener, hiddenInventory, rewrite,
                new HiddenInventoryBridge(hiddenInventory, mode));

        plugin.getInventoryManager().getRegistries().writable(Registries.CLEAR_INVENTORY_MODE).register(plugin, mode);
        packetListener.addRewriter(rewrite);
        packetListener.addIncomingListener(rewrite);
        Bukkit.getPluginManager().registerEvents(support, plugin);
        return support;
    }

    /**
     * Starts drawing the buttons and animations of the hidden player inventories. Once zMenu is enabled.
     */
    public void registerMenuListener() {
        this.plugin.getInventoryManager().registerInventoryListener(this.bridge);
    }

    public void uninstall() {
        this.plugin.getInventoryManager().unregisterInventoryListener(this.bridge);
        this.packetListener.removeRewriter(this.rewrite);
        this.packetListener.removeIncomingListener(this.rewrite);
        HandlerList.unregisterAll(this);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.hiddenInventory.forget(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        this.hiddenInventory.onRespawn(event.getPlayer().getUniqueId());
    }
}
