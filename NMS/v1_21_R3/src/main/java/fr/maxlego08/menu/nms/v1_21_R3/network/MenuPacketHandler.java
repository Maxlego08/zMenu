package fr.maxlego08.menu.nms.v1_21_R3.network;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * The Netty handler of one player, injected before Minecraft's {@code packet_handler}: drops and rewrites outgoing
 * packets, shows incoming ones to the incoming listeners, redirects or copies them.
 */
final class MenuPacketHandler extends ChannelDuplexHandler {

    final Set<Class<? extends Packet<ClientGamePacketListener>>> discardRules = Collections.newSetFromMap(new ConcurrentHashMap<>());

    final Map<Class<? extends Packet<? super ServerGamePacketListener>>,
            PacketQueue<Packet<? super ServerGamePacketListener>>> redirections = new ConcurrentHashMap<>();

    final Map<Class<? extends Packet<? super ServerGamePacketListener>>,
            PacketQueue<Packet<? super ServerGamePacketListener>>> listeners = new ConcurrentHashMap<>();

    private final Channel channel;
    private final Player player;
    private final UUID playerUniqueId;
    private final List<OutgoingRewriter> rewriters;
    private final List<IncomingListener> incomingListeners;
    private final BiConsumer<Object, Throwable> failure;

    /**
     * @param rewriters         the rewriters of every player, read on each packet (a concurrent list)
     * @param incomingListeners the incoming listeners of every player, read on each packet (a concurrent list)
     * @param failure           told when a rewriter or an incoming listener throws; the packet then goes on as that
     *                          rewriter received it, or reaches the server anyway
     */
    MenuPacketHandler(@NotNull Channel channel, @NotNull Player player, @NotNull List<OutgoingRewriter> rewriters,
                      @NotNull List<IncomingListener> incomingListeners, @NotNull BiConsumer<Object, Throwable> failure) {
        this.channel = channel;
        this.player = player;
        this.playerUniqueId = player.getUniqueId();
        this.rewriters = rewriters;
        this.incomingListeners = incomingListeners;
        this.failure = failure;
    }

    void sendPacket(Packet<? super ClientGamePacketListener> packet) {
        if (!this.channel.eventLoop().inEventLoop()) {
            this.channel.eventLoop().execute(() -> this.sendPacket(packet));
            return;
        }

        this.channel.writeAndFlush(packet, new ForceChannelPromise(this.channel.newPromise().channel()));
    }

    @SuppressWarnings("unchecked")
    @Override
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
        if (!(msg instanceof Packet<?> packet) || promise instanceof ForceChannelPromise) {
            ctx.write(msg, promise);
            return;
        }

        if (packet instanceof ClientboundBundlePacket bundle) {
            List<Packet<? super ClientGamePacketListener>> kept = new ArrayList<>();
            boolean changed = false;
            for (Packet<? super ClientGamePacketListener> subPacket : bundle.subPackets()) {
                Packet<?> out = this.filterOutgoing(subPacket);
                if (out != subPacket) changed = true;
                if (out != null) kept.add((Packet<? super ClientGamePacketListener>) out);
            }

            if (kept.isEmpty()) promise.setSuccess();
            else ctx.write(changed ? new ClientboundBundlePacket(kept) : bundle, promise);
            return;
        }

        Packet<?> out = this.filterOutgoing(packet);
        if (out == null) promise.setSuccess();
        else ctx.write(out, promise);
    }

    private @Nullable Packet<?> filterOutgoing(Packet<?> packet) {
        if (this.discardRules.contains(packet.getClass())) return null;
        Packet<?> current = packet;
        for (OutgoingRewriter rewriter : this.rewriters) {
            try {
                Packet<?> rewritten = rewriter.rewrite(this.playerUniqueId, current);
                if (rewritten == null) return null;
                current = rewritten;
            } catch (RuntimeException | LinkageError exception) {
                this.failure.accept(rewriter, exception);
            }
        }
        return current;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (!(msg instanceof Packet<?> packet)) {
            super.channelRead(ctx, msg);
            return;
        }

        for (IncomingListener incomingListener : this.incomingListeners) {
            try {
                incomingListener.onIncoming(this.player, packet);
            } catch (RuntimeException | LinkageError exception) {
                this.failure.accept(incomingListener, exception);
            }
        }

        @SuppressWarnings("unchecked")
        var p = (Packet<? super ServerGamePacketListener>) packet;

        var listener = this.listeners.get(packet.getClass());
        if (listener != null) listener.offer(p);

        var redirect = this.redirections.get(packet.getClass());
        if (redirect != null) redirect.offer(p);
        else super.channelRead(ctx, packet);
    }
}
