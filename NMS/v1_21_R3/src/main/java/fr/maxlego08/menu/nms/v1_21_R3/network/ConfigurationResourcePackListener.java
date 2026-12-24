package fr.maxlego08.menu.nms.v1_21_R3.network;

import com.mojang.authlib.GameProfile;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.zcore.logger.Logger;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import io.netty.util.AttributeKey;
import io.papermc.paper.network.ChannelInitializeListenerHolder;
import net.kyori.adventure.key.Key;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerConnectionListener;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Tells the canvases what Bukkit does not: the answers to the resource packs sent while a player joins, the refusals
 * of required packs, and the packs the server removes from a client, which the client does not answer to.
 */
public final class ConfigurationResourcePackListener {

    private static final Key LISTENER_KEY = Key.key("zmenu", "configuration_resource_pack");
    private static final String MC_HANDLER = "packet_handler";
    private static final String HANDLER = "zmenu_configuration_resource_pack";
    private static final AttributeKey<Set<UUID>> REQUIRED_PACKS = AttributeKey.valueOf("zmenu_required_packs");
    private static final MethodHandle PROFILE_ID = findProfileId();

    private ConfigurationResourcePackListener() {
    }

    public static void register(MenuPlugin plugin) {
        if (ChannelInitializeListenerHolder.hasListener(LISTENER_KEY)) return;
        Handler handler = new Handler(plugin);
        ChannelInitializeListenerHolder.addListener(LISTENER_KEY, channel -> {
            ChannelPipeline pipeline = channel.pipeline();
            if (pipeline.get(HANDLER) != null) return;
            if (pipeline.get(MC_HANDLER) != null) pipeline.addBefore(MC_HANDLER, HANDLER, handler);
            else pipeline.addLast(HANDLER, handler);
        });
    }

    /**
     * Stops adding the handler to new connections and removes it from the open ones, so no channel keeps a
     * reference to the plugin once it is disabled.
     */
    public static void unregister() {
        ChannelInitializeListenerHolder.removeListener(LISTENER_KEY);
        ServerConnectionListener listener = MinecraftServer.getServer().getConnection();
        if (listener == null) return;
        List<Connection> connections = listener.getConnections();
        List<Channel> channels = new ArrayList<>();
        synchronized (connections) {
            for (Connection connection : connections) {
                if (connection.channel != null) channels.add(connection.channel);
            }
        }
        for (Channel channel : channels) {
            channel.eventLoop().execute(() -> {
                if (channel.pipeline().get(HANDLER) != null) channel.pipeline().remove(HANDLER);
            });
        }
    }

    private static MethodHandle findProfileId() {
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        MethodType type = MethodType.methodType(UUID.class);
        for (String name : new String[]{"id", "getId"}) {
            try {
                return lookup.findVirtual(GameProfile.class, name, type);
            } catch (NoSuchMethodException | IllegalAccessException ignored) {
            }
        }
        return null;
    }

    private static UUID profileId(GameProfile profile) throws Throwable {
        if (PROFILE_ID == null || profile == null) return null;
        return (UUID) PROFILE_ID.invoke(profile);
    }

    private static UUID playerId(PacketListener listener) throws Throwable {
        if (listener instanceof ServerGamePacketListenerImpl game) return game.player.getUUID();
        if (listener instanceof ServerConfigurationPacketListenerImpl configuration) return profileId(configuration.getOwner());
        return null;
    }

    @ChannelHandler.Sharable
    private static final class Handler extends ChannelDuplexHandler {

        private final MenuPlugin plugin;

        private Handler(MenuPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
            if (msg instanceof ServerboundResourcePackPacket packet) {
                try {
                    this.report(ctx, packet);
                } catch (Throwable throwable) {
                    if (Configuration.enableDebug) {
                        Logger.info("[Canvas] Could not read a resource pack answer: " + throwable, Logger.LogType.WARNING);
                    }
                }
            }
            super.channelRead(ctx, msg);
        }

        @Override
        public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
            if (msg instanceof ClientboundBundlePacket bundle) {
                for (Packet<?> packet : bundle.subPackets()) this.sent(ctx, packet);
            } else {
                this.sent(ctx, msg);
            }
            super.write(ctx, msg, promise);
        }

        private void sent(ChannelHandlerContext ctx, Object msg) {
            if (msg instanceof ClientboundResourcePackPopPacket packet) {
                this.tryForget(ctx, packet);
            } else if (msg instanceof ClientboundResourcePackPushPacket packet) {
                Set<UUID> required = requiredPacks(ctx);
                if (packet.required()) required.add(packet.id());
                else required.remove(packet.id());
            }
        }

        // Only used on the event loop of the channel
        private static Set<UUID> requiredPacks(ChannelHandlerContext ctx) {
            ctx.channel().attr(REQUIRED_PACKS).setIfAbsent(new HashSet<>());
            return ctx.channel().attr(REQUIRED_PACKS).get();
        }

        private void tryForget(ChannelHandlerContext ctx, ClientboundResourcePackPopPacket packet) {
            try {
                this.forget(ctx, packet);
            } catch (Throwable throwable) {
                if (Configuration.enableDebug) {
                    Logger.info("[Canvas] Could not read a resource pack removal: " + throwable, Logger.LogType.WARNING);
                }
            }
        }

        private void forget(ChannelHandlerContext ctx, ClientboundResourcePackPopPacket packet) throws Throwable {
            CanvasManager canvasManager = this.plugin.getCanvasManager();
            if (canvasManager == null) return;

            if (!(ctx.pipeline().get(MC_HANDLER) instanceof Connection connection)) return;
            UUID uniqueId = playerId(connection.getPacketListener());
            if (uniqueId == null) return;

            if (Configuration.enableDebug) {
                Logger.info("[Canvas] Resource pack " + packet.id().map(UUID::toString).orElse("(all)") + " of " + uniqueId + " removed by the server");
            }
            canvasManager.forgetResourcePack(uniqueId, packet.id().orElse(null));
        }

        private void report(ChannelHandlerContext ctx, ServerboundResourcePackPacket packet) throws Throwable {
            CanvasManager canvasManager = this.plugin.getCanvasManager();
            if (canvasManager == null) return;

            if (!(ctx.pipeline().get(MC_HANDLER) instanceof Connection connection)) return;
            UUID uniqueId = playerId(connection.getPacketListener());
            if (uniqueId == null) return;

            boolean required = requiredPacks(ctx).contains(packet.id());
            if (!(connection.getPacketListener() instanceof ServerConfigurationPacketListenerImpl)) {
                // Bukkit reports the answers given in the world, but not whether the pack was required
                if (required && packet.action() == ServerboundResourcePackPacket.Action.DECLINED) canvasManager.declineResourcePack(uniqueId, packet.id(), true);
                return;
            }

            if (Configuration.enableDebug) {
                Logger.info("[Canvas] Resource pack " + packet.id() + " of " + uniqueId + " while joining: " + packet.action());
            }
            switch (packet.action()) {
                case SUCCESSFULLY_LOADED -> canvasManager.reportResourcePack(uniqueId, packet.id(), true);
                case DECLINED -> canvasManager.declineResourcePack(uniqueId, packet.id(), required);
                case FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD, DISCARDED -> canvasManager.reportResourcePack(uniqueId, packet.id(), false);
                default -> {
                }
            }
        }
    }
}
