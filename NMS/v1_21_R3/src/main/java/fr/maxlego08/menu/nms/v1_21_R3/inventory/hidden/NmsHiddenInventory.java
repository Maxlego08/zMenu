package fr.maxlego08.menu.nms.v1_21_R3.inventory.hidden;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.inventory.hidden.HiddenInventory;
import fr.maxlego08.menu.nms.v1_21_R3.network.NMSMenuPacketListener;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hides the player inventory with Minecraft's own packets, sent through zMenu's Netty handler.
 */
final class NmsHiddenInventory extends HiddenInventory<ItemStack> {

    private final NMSMenuPacketListener packetListener;
    private final Set<UUID> notInjected = ConcurrentHashMap.newKeySet();

    NmsHiddenInventory(@NotNull MenuPlugin plugin, @NotNull NMSMenuPacketListener packetListener) {
        super(plugin);
        this.packetListener = packetListener;
    }

    @Override
    protected @NotNull ItemStack toPacketItem(org.bukkit.inventory.@NotNull ItemStack itemStack) {
        return CraftItemStack.asNMSCopy(itemStack);
    }

    @Override
    protected @NotNull ItemStack emptyItem() {
        return ItemStack.EMPTY;
    }

    /**
     * Without zMenu's handler on the player's connection nothing can be hidden: the player sees their real items, which
     * stay in place and cannot be taken out while the menu cancels the clicks. Reported once per player.
     */
    @Override
    protected void sendSlot(@NotNull Player player, int slot, @NotNull ItemStack item) {
        if (!this.packetListener.isInjected(player)) {
            if (this.notInjected.add(player.getUniqueId())) {
                Logger.info("The inventory of " + player.getName() + " cannot be hidden: zMenu's packet handler is not on their connection.", Logger.LogType.WARNING);
            }
            return;
        }
        this.packetListener.sendPacket(player, new ClientboundSetPlayerInventoryPacket(slot, item));
    }

    @Override
    public void forget(@NotNull UUID playerUniqueId) {
        super.forget(playerUniqueId);
        this.notInjected.remove(playerUniqueId);
    }
}
