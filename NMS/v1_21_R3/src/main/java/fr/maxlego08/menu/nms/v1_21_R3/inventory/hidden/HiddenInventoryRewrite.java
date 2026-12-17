package fr.maxlego08.menu.nms.v1_21_R3.inventory.hidden;

import fr.maxlego08.menu.inventory.hidden.HiddenInventoryRewriter;
import fr.maxlego08.menu.inventory.hidden.HiddenInventoryState;
import fr.maxlego08.menu.nms.v1_21_R3.network.IncomingListener;
import fr.maxlego08.menu.nms.v1_21_R3.network.OutgoingRewriter;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.item.ItemStack;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Rewrites every outgoing packet that carries a player inventory slot from the player's hidden state, so a resync from
 * the server never shows a hidden item, and follows the clicks that need the inventory sent again.
 */
final class HiddenInventoryRewrite implements OutgoingRewriter, IncomingListener {

    private final NmsHiddenInventory hiddenInventory;
    private final ContentPacketAccess<ClientboundContainerSetContentPacket, ItemStack> contentAccess;

    HiddenInventoryRewrite(@NotNull NmsHiddenInventory hiddenInventory, @NotNull ContentPacketAccess<ClientboundContainerSetContentPacket, ItemStack> contentAccess) {
        this.hiddenInventory = hiddenInventory;
        this.contentAccess = contentAccess;
    }

    @Override
    public Packet<?> rewrite(@NotNull UUID playerUniqueId, @NotNull Packet<?> packet) {
        HiddenInventoryState<ItemStack> state = this.hiddenInventory.state(playerUniqueId);
        if (state == null || !state.isHiding()) return packet;

        if (packet instanceof ClientboundContainerSetContentPacket content) {
            int containerId = this.contentAccess.containerId(content);
            List<ItemStack> items = HiddenInventoryRewriter.rewriteContent(state, containerId, this.contentAccess.items(content));
            if (items == null) return packet;
            return this.contentAccess.create(containerId, this.contentAccess.stateId(content), items, this.contentAccess.carriedItem(content));
        }

        if (packet instanceof ClientboundContainerSetSlotPacket slot) {
            ItemStack hidden = HiddenInventoryRewriter.rewriteSlot(state, slot.getContainerId(), slot.getSlot());
            if (hidden == null) return packet;
            return new ClientboundContainerSetSlotPacket(slot.getContainerId(), slot.getStateId(), slot.getSlot(), hidden);
        }

        if (packet instanceof ClientboundSetPlayerInventoryPacket playerSlot) {
            ItemStack hidden = HiddenInventoryRewriter.rewritePlayerSlot(state, playerSlot.slot());
            if (hidden == null) return packet;
            return new ClientboundSetPlayerInventoryPacket(playerSlot.slot(), hidden);
        }

        return packet;
    }

    @Override
    public void onIncoming(@NotNull Player player, @NotNull Packet<?> packet) {
        if (packet instanceof ServerboundContainerClickPacket) {
            this.hiddenInventory.onClickWindow(player);
        }
    }
}
