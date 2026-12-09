package fr.maxlego08.menu.hooks.packetevents.feature;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetPlayerInventory;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowItems;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.inventory.hidden.HiddenInventory;
import fr.maxlego08.menu.inventory.hidden.HiddenInventoryRewriter;
import fr.maxlego08.menu.inventory.hidden.HiddenInventoryState;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Hides the player inventory with packets for menus using {@link PacketClearInventoryMode}, through PacketEvents.
 * <p>
 * The real items stay in the player inventory on the server. Every slot zMenu changes is kept in the player's
 * {@link HiddenInventoryState}, and every outgoing packet that carries a player slot is rewritten from it, so a resync
 * from the server (a cancelled click, {@link Player#updateInventory()}, a state id mismatch) cannot show the real
 * items while the menu is open.
 */
public class HiddenInventoryFeature extends HiddenInventory<ItemStack> {

    private final MenuPlugin plugin;

    public HiddenInventoryFeature(@NotNull MenuPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
    }

    /**
     * Registers {@code zmenu:packet_event}, which menus choose with {@code clear-inventory-type: packet_event}.
     */
    public @NotNull PacketClearInventoryMode registerClearInventoryMode() {
        PacketClearInventoryMode mode = new PacketClearInventoryMode(this);
        this.plugin.getInventoryManager().getRegistries().writable(Registries.CLEAR_INVENTORY_MODE).register(this.plugin, mode);
        return mode;
    }

    @Override
    protected @NotNull ItemStack toPacketItem(org.bukkit.inventory.@NotNull ItemStack itemStack) {
        return SpigotConversionUtil.fromBukkitItemStack(itemStack);
    }

    @Override
    protected @NotNull ItemStack emptyItem() {
        return ItemStack.EMPTY;
    }

    @Override
    protected void sendSlot(@NotNull Player player, int slot, @NotNull ItemStack item) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, new WrapperPlayServerSetPlayerInventory(slot, item));
    }

    public void rewriteWindowItems(@NotNull PacketSendEvent event, @NotNull UUID playerUniqueId, @NotNull WrapperPlayServerWindowItems wrapper) {
        HiddenInventoryState<ItemStack> state = this.state(playerUniqueId);
        if (state == null) return;
        List<ItemStack> items = HiddenInventoryRewriter.rewriteContent(state, wrapper.getWindowId(), wrapper.getItems());
        if (items == null) return;
        wrapper.setItems(items);
        event.markForReEncode(true);
    }

    public void rewriteSetSlot(@NotNull PacketSendEvent event, @NotNull UUID playerUniqueId, @NotNull WrapperPlayServerSetSlot wrapper) {
        HiddenInventoryState<ItemStack> state = this.state(playerUniqueId);
        if (state == null) return;
        ItemStack hidden = HiddenInventoryRewriter.rewriteSlot(state, wrapper.getWindowId(), wrapper.getSlot());
        if (hidden == null) return;
        wrapper.setItem(hidden);
        event.markForReEncode(true);
    }

    public void rewriteSetPlayerInventory(@NotNull PacketSendEvent event, @NotNull UUID playerUniqueId, @NotNull WrapperPlayServerSetPlayerInventory wrapper) {
        HiddenInventoryState<ItemStack> state = this.state(playerUniqueId);
        if (state == null) return;
        ItemStack hidden = HiddenInventoryRewriter.rewritePlayerSlot(state, wrapper.getSlot());
        if (hidden == null) return;
        wrapper.setStack(hidden);
        event.markForReEncode(true);
    }
}
