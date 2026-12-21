package fr.maxlego08.menu.nms.v1_21_R3.inventory.inventories;

import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.view.AnvilMenuView;
import fr.maxlego08.menu.api.menu.view.PlacedItem;
import fr.maxlego08.menu.api.menu.type.AnvilMenu;
import fr.maxlego08.menu.api.menu.option.TextChange;
import fr.maxlego08.menu.api.menu.option.TextChangeType;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.view.ContainerMenuView;
import fr.maxlego08.menu.nms.v1_21_R3.network.NMSMenuPacketListener;
import fr.maxlego08.menu.nms.v1_21_R3.network.PacketQueue;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The view of an anvil menu: a container view whose rename packets are redirected to it while it is open, to follow
 * the text the player types. The redirect starts when the view is shown and stops when it closes, unless the next
 * menu is an anvil that redirects them itself.
 */
public class NmsAnvilMenuView extends ContainerMenuView implements AnvilMenuView {
    private volatile PacketQueue<Packet<? super ServerGamePacketListener>> incomingPackets;
    private volatile String currentText = "";
    private volatile int containerId;

    /**
     * Whether the packet the client sends with the default text when the anvil opens was seen; that one is ignored.
     */
    private volatile boolean firstPacketReceived = false;

    /**
     * The longest name the vanilla anvil accepts: the server ignores a longer one.
     */
    static final int MAX_NAME_LENGTH = 50;

    /**
     * The text of a rename packet as the vanilla anvil reads it, or null when the anvil would ignore it: the packet
     * skips the server's own handler, so a modified client could send any text.
     */
    static String filterName(String name) {
        if (name == null) return "";
        StringBuilder builder = new StringBuilder(Math.min(name.length(), MAX_NAME_LENGTH + 1));
        for (int index = 0; index < name.length(); index++) {
            char character = name.charAt(index);
            if (character != '§' && character >= ' ' && character != 127) {
                builder.append(character);
                if (builder.length() > MAX_NAME_LENGTH) return null;
            }
        }
        return builder.toString();
    }

    private TextChange updateText(String newText) {
        TextChange change = TextChange.compute(this.currentText, newText);
        this.currentText = newText;
        return change;
    }

    @Override
    protected void onPostOpen(@NotNull MenuPlugin plugin, @NotNull MenuOpenRequest request) {

        this.containerId = ((CraftPlayer) request.player()).getHandle().containerMenu.containerId;

        super.onPostOpen(plugin, request);
    }

    @Override
    public @NotNull String getCurrentText() {
        return this.currentText;
    }

    @Override
    public void postOpen(@NotNull MenuPlugin plugin, @NotNull MenuOpenRequest request) {
        NMSMenuPacketListener listener = NMSMenuPacketListener.find();
        if (listener == null) {
            super.postOpen(plugin, request);
            return;
        }
        Player player = request.player();
        this.incomingPackets = PacketQueue.<Packet<? super ServerGamePacketListener>>builder()
                .on(ServerboundRenameItemPacket.class, packet -> {
                    if (!(this.getMenuInventory() instanceof AnvilMenu anvilInventory)) return;

                    String name = filterName(packet.getName());
                    if (name == null) return;
                    TextChange textChange = this.updateText(name);

                    if (!this.firstPacketReceived && textChange.type() == TextChangeType.EQUAL) {
                        this.firstPacketReceived = true;
                        return;
                    }

                    Placeholders placeholders = new Placeholders();

                    PlacedItem item = this.getItem(2);

                    AbstractContainerMenu menu = ((CraftPlayer) player).getHandle().containerMenu;
                    if (item != null && menu.containerId == this.containerId) {
                        ItemStack nmsCopy = CraftItemStack.asNMSCopy(item.getDisplayItem());
                        ClientboundContainerSetSlotPacket clientboundContainerSetSlotPacket = new ClientboundContainerSetSlotPacket(
                                this.containerId,
                                menu.incrementStateId(),
                                2,
                                nmsCopy
                        );

                        listener.sendPacket(player, clientboundContainerSetSlotPacket);
                    }

                    placeholders.register("type", textChange.type().name());
                    placeholders.registerRaw("old_text", textChange.oldText());
                    switch (textChange.type()) {
                        case ADDED, REMOVED -> {
                            placeholders.registerRaw("char", String.valueOf(textChange.changedChar()));
                            placeholders.registerRaw("new_text", textChange.newText());
                        }
                        case CLEARED -> placeholders.registerRaw("new_text", "");
                        case REPLACED, EQUAL -> placeholders.registerRaw("new_text", textChange.newText());
                    }

                    for (Requirement requirement : anvilInventory.getRenameRequirements()) {
                        requirement.execute(MenuContext.of(this, player, null, placeholders, MenuTrigger.ANVIL_TEXT));
                    }

                    List<Button> buttons = this.getButtons();
                    for (Button button : buttons) {
                        button.onAnvilTextChange(player, this, textChange, placeholders);
                    }

                })
                .build()
                .schedule(plugin, player);

        listener.redirectIncoming(player, ServerboundRenameItemPacket.class, this.incomingPackets);

        super.postOpen(plugin, request);
    }

    @Override
    protected void onClosed(@NotNull CloseReason reason) {
        PacketQueue<Packet<? super ServerGamePacketListener>> queue = this.incomingPackets;
        Player player = this.getPlayer();
        if (queue != null) {
            queue.cancel();
            NMSMenuPacketListener listener = NMSMenuPacketListener.find();
            if (player != null && listener != null) listener.stopRedirecting(player, ServerboundRenameItemPacket.class, queue);
        }
        super.onClosed(reason);
    }
}