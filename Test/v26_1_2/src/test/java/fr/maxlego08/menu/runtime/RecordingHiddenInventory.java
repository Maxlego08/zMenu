package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.inventory.hidden.HiddenInventory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * A {@link HiddenInventory} whose packet items are material names, recording the slots it sends instead of sending
 * packets: what the NMS and PacketEvents hooks do on a real server, without the network.
 */
final class RecordingHiddenInventory extends HiddenInventory<String> {

    static final String AIR = "AIR";

    final List<Sent> sent = new ArrayList<>();

    RecordingHiddenInventory(@NotNull MenuPlugin plugin) {
        super(plugin);
    }

    @Override
    protected @NotNull String toPacketItem(@NotNull ItemStack itemStack) {
        return itemStack.getType().name();
    }

    @Override
    protected @NotNull String emptyItem() {
        return AIR;
    }

    @Override
    protected void sendSlot(@NotNull Player player, int slot, @NotNull String item) {
        this.sent.add(new Sent(slot, item));
    }

    /**
     * @return the items sent to the slot, in order
     */
    List<String> sentTo(int slot) {
        return this.sent.stream().filter(sent -> sent.slot() == slot).map(Sent::item).toList();
    }

    record Sent(int slot, String item) {
    }
}
