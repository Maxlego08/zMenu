package fr.maxlego08.menu.nms.v1_21_R3.network;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.zcore.logger.Logger;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelPipeline;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Intercepts Netty packets per player for ZMenu's custom inventory system.
 * Injected before Minecraft's own packet_handler in the pipeline.
 */
public class NMSMenuPacketListener implements Listener {

    private static final String MC_HANDLER = "packet_handler";
    private static final String MENU_HANDLER = "zmenu_packet_handler";

    private static NMSMenuPacketListener instance;

    private final MenuPlugin plugin;
    private final Map<UUID, MenuPacketHandler> handlers = new ConcurrentHashMap<>();
    private final List<OutgoingRewriter> rewriters = new CopyOnWriteArrayList<>();
    private final List<IncomingListener> incomingListeners = new CopyOnWriteArrayList<>();
    private final Set<Class<?>> failedHooks = ConcurrentHashMap.newKeySet();

    private NMSMenuPacketListener(MenuPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getOnlinePlayers().forEach(this::inject);
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public static void init(MenuPlugin plugin) {
        if (instance != null) throw new IllegalStateException("Already initialised");
        instance = new NMSMenuPacketListener(plugin);
    }

    public static NMSMenuPacketListener get() {
        if (instance == null) throw new IllegalStateException("Not initialised");
        return instance;
    }

    /**
     * @return The listener, or null when it was not initialised, or shut down.
     */
    public static @Nullable NMSMenuPacketListener find() {
        return instance;
    }

    /**
     * Call on plugin disable to clean up all injected handlers.
     */
    public void shutdown() {
        Bukkit.getOnlinePlayers().forEach(this::eject);
        this.rewriters.clear();
        this.incomingListeners.clear();
        instance = null;
    }

    /**
     * Block an outgoing packet type from reaching the player.
     * Useful to suppress vanilla inventory updates while a custom GUI is open.
     */
    public void discardOutgoing(Player player, Class<? extends Packet<ClientGamePacketListener>> type) {
        this.handler(player).discardRules.add(type);
    }

    public void stopDiscarding(Player player, Class<? extends Packet<ClientGamePacketListener>> type) {
        this.handler(player).discardRules.remove(type);
    }

    /**
     * Rewrites the outgoing packets of every player, from now on, after the discard rules.
     */
    public void addRewriter(@NotNull OutgoingRewriter rewriter) {
        this.rewriters.add(rewriter);
    }

    public void removeRewriter(@NotNull OutgoingRewriter rewriter) {
        this.rewriters.remove(rewriter);
    }

    /**
     * Shows every packet sent by any player to the listener, from now on.
     */
    public void addIncomingListener(@NotNull IncomingListener listener) {
        this.incomingListeners.add(listener);
    }

    public void removeIncomingListener(@NotNull IncomingListener listener) {
        this.incomingListeners.remove(listener);
    }

    /**
     * @return whether the player's packets go through zMenu's handler; when they do not, nothing is discarded,
     * rewritten nor redirected for them
     */
    public boolean isInjected(@NotNull Player player) {
        return this.handlers.containsKey(player.getUniqueId());
    }

    /**
     * Send a packet directly to the player, bypassing normal server logic and the rewriters.
     */
    public void sendPacket(Player player, Packet<? super ClientGamePacketListener> packet) {
        this.handler(player).sendPacket(packet);
    }

    /**
     * Send multiple packets as a single bundle.
     */
    public void sendPackets(Player player, List<Packet<? super ClientGamePacketListener>> packets) {
        if (packets.isEmpty()) return;
        this.sendPacket(player, new ClientboundBundlePacket(packets));
    }

    /**
     * Redirect an incoming packet type into a queue instead of letting it reach the server.
     * Use this to intercept inventory clicks, slot changes, etc.
     */
    public <T extends Packet<? super ServerGamePacketListener>> void redirectIncoming(
            Player player,
            Class<? extends T> type,
            PacketQueue<Packet<? super ServerGamePacketListener>> queue) {
        this.handler(player).redirections.put(type, queue);
    }

    /**
     * Stops redirecting a packet type to the given queue; a redirect another queue took over since is kept.
     */
    public void stopRedirecting(Player player, Class<? extends Packet<ServerGamePacketListener>> type,
                                PacketQueue<Packet<? super ServerGamePacketListener>> queue) {
        this.handler(player).redirections.remove(type, queue);
    }

    /**
     * Listen to an incoming packet type WITHOUT blocking it.
     * The packet still reaches the server; a copy lands in your queue.
     */
    public <T extends Packet<? super ServerGamePacketListener>> void listenIncoming(
            Player player,
            Class<? extends T> type,
            PacketQueue<Packet<? super ServerGamePacketListener>> queue) {
        this.handler(player).listeners.put(type, queue);
    }

    public void stopListening(Player player, Class<? extends Packet<? super ServerGamePacketListener>> type) {
        this.handler(player).listeners.remove(type);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    private void onJoin(PlayerJoinEvent e) {
        this.inject(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onQuit(PlayerQuitEvent e) {
        this.handlers.remove(e.getPlayer().getUniqueId());
    }

    private void inject(Player player) {
        if (this.handlers.containsKey(player.getUniqueId())) return;
        try {
            Channel channel = ((CraftPlayer) player).getHandle().connection.connection.channel;
            MenuPacketHandler handler = new MenuPacketHandler(channel, player, this.rewriters, this.incomingListeners, this::onHookFailure);

            ChannelPipeline pipeline = channel.pipeline();

            if (pipeline.get(MENU_HANDLER) != null)
                return;

            if (pipeline.get(MC_HANDLER) != null) {
                pipeline.addBefore(MC_HANDLER, MENU_HANDLER, handler);
                this.handlers.put(player.getUniqueId(), handler);
                return;
            }

            for (String name : pipeline.names()) {
                if (pipeline.get(name) instanceof ChannelDuplexHandler) {
                    pipeline.addAfter(name, MENU_HANDLER, handler);
                    this.handlers.put(player.getUniqueId(), handler);
                    return;
                }
            }

            pipeline.addLast(MENU_HANDLER, handler);
            this.handlers.put(player.getUniqueId(), handler);
        } catch (Exception exception) {
            Logger.info("Failed to inject packet handler for player " + player.getName() + ": " + exception.getMessage(), Logger.LogType.WARNING);
        }
    }

    private void onHookFailure(Object hook, Throwable exception) {
        if (!this.failedHooks.add(hook.getClass())) return;
        String what = hook instanceof OutgoingRewriter
                ? "A packet rewriter failed, the packet was sent as it was before it"
                : "An incoming packet listener failed, the packet reached the server anyway";
        Logger.error(what + " (reported once): " + hook.getClass().getName(), exception);
    }

    private void eject(Player player) {
        this.handlers.remove(player.getUniqueId());
        Channel channel = ((CraftPlayer) player).getHandle().connection.connection.channel;
        try {
            channel.pipeline().remove(MENU_HANDLER);
        } catch (NoSuchElementException ignored) {
        }
    }

    private MenuPacketHandler handler(Player player) {
        MenuPacketHandler h = this.handlers.get(player.getUniqueId());
        if (h == null) throw new IllegalStateException("No handler for player: " + player.getName());
        return h;
    }
}
