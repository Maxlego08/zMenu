package fr.maxlego08.menu.nms.v1_21_R3.network;

import net.minecraft.network.protocol.Packet;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Sees every packet a player sends, before the server handles it. Registered with
 * {@link NMSMenuPacketListener#addIncomingListener(IncomingListener)}; cannot change nor stop the packet.
 *
 * <p>Runs on the network thread of the player: it must be fast, thread-safe, and must not touch the Bukkit API except
 * to schedule work, for example on the player's entity scheduler.</p>
 */
@FunctionalInterface
public interface IncomingListener {

    void onIncoming(@NotNull Player player, @NotNull Packet<?> packet);
}
