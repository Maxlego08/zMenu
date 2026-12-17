package fr.maxlego08.menu.nms.v1_21_R3.network;

import net.minecraft.network.protocol.Packet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Changes the packets the server sends to a player, before they are encoded. Registered with
 * {@link NMSMenuPacketListener#addRewriter(OutgoingRewriter)}; asked for every packet, and for every packet of a
 * bundle, that no discard rule dropped. Packets zMenu sends with {@link NMSMenuPacketListener#sendPacket} are never
 * rewritten.
 *
 * <p>Runs on the network thread of the player: it must be fast for the packets it does not change, thread-safe, and
 * must not touch the Bukkit API. It never modifies the packet it receives; it returns a new one.</p>
 */
@FunctionalInterface
public interface OutgoingRewriter {

    /**
     * @param playerUniqueId the player the packet is sent to
     * @param packet         the packet, possibly already changed by another rewriter
     * @return {@code packet} itself to send it as it is, another packet to send instead, or null to drop it
     */
    @Nullable Packet<?> rewrite(@NotNull UUID playerUniqueId, @NotNull Packet<?> packet);
}
