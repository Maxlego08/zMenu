package fr.maxlego08.menu.nms.v1_21_R3.inventory.inventories;

import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.engine.AnvilInventoryEngine;
import fr.maxlego08.menu.api.menu.engine.ItemButton;
import fr.maxlego08.menu.api.menu.type.AnvilInventory;
import fr.maxlego08.menu.api.menu.option.TextChange;
import fr.maxlego08.menu.api.menu.option.TextChangeType;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.inventory.VInventory;
import fr.maxlego08.menu.inventory.inventories.InventoryDefault;
import fr.maxlego08.menu.nms.v1_21_R3.network.NMSMenuPacketListener;
import fr.maxlego08.menu.nms.v1_21_R3.network.PacketQueue;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class AnvilInventoryDefault extends InventoryDefault implements AnvilInventoryEngine {
    private PacketQueue<Packet<? super ServerGamePacketListener>> incomingPackets;
    private String currentText = "";
    private volatile int containerId;


    private boolean firstPacketReceived = false;

    private TextChange updateText(String newText) {
        if (newText == null) newText = "";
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
        Player player = request.player();
        this.incomingPackets = PacketQueue.<Packet<? super ServerGamePacketListener>>builder()
                .on(ServerboundRenameItemPacket.class, packet -> {
                    if (!(this.getMenuInventory() instanceof AnvilInventory anvilInventory)) return;

                    TextChange textChange = this.updateText(packet.getName());

                    if (!this.firstPacketReceived && textChange.type() == TextChangeType.EQUAL) {
                        // The client sends an initial packet with the default text when the menu is opened, ignore it
                        this.firstPacketReceived = true;
                        return;
                    }

                    Placeholders placeholders = new Placeholders();

                    ItemButton item = this.getItem(2);

                    if (item != null) {
                        ItemStack nmsCopy = CraftItemStack.asNMSCopy(item.getDisplayItem());
                        ClientboundContainerSetSlotPacket clientboundContainerSetSlotPacket = new ClientboundContainerSetSlotPacket(
                                this.containerId,
                                8,
                                2,
                                nmsCopy
                        );

                        NMSMenuPacketListener.get().sendPacket(player, clientboundContainerSetSlotPacket);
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
                        requirement.execute(player, null, this, placeholders);
                    }

                    List<Button> buttons = this.getButtons();
                    for (Button button : buttons) {
                        button.onAnvilTextChange(player, this, textChange, placeholders);
                    }

                })
                .build()
                .schedule(plugin, player);

        NMSMenuPacketListener.get().redirectIncoming(player, ServerboundRenameItemPacket.class, this.incomingPackets);

        super.postOpen(plugin, request);
    }

    @Override
    protected void onClose(InventoryCloseEvent event, MenuPlugin plugin, Player player) {
        NMSMenuPacketListener.get().stopRedirecting(player, ServerboundRenameItemPacket.class);
        this.incomingPackets.cancel();
        super.onClose(event, plugin, player);
    }

    @Override
    protected void onInventorySwitch(InventoryCloseEvent event, Player player, VInventory newInventoryEngine) {
        // Don't
        if (!(newInventoryEngine instanceof AnvilInventoryEngine)) {
            this.onClose(event, this.plugin, player);
        } else {
            this.incomingPackets.cancel();
            super.onClose(event, this.plugin, player);
        }
    }
}