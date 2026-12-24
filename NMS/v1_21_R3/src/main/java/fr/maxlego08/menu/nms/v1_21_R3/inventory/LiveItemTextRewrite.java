package fr.maxlego08.menu.nms.v1_21_R3.inventory;

import fr.maxlego08.menu.click.LiveItemText;
import fr.maxlego08.menu.nms.v1_21_R3.inventory.hidden.ContentPacketAccess;
import fr.maxlego08.menu.nms.v1_21_R3.network.OutgoingRewriter;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetCursorItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Writes the text of {@link LiveItemText} on the items sent to a player. Nothing has to be undone when the client sends an
 * item back: the hidden tag tells which item it is, whatever its text.
 */
public final class LiveItemTextRewrite implements OutgoingRewriter {

    private final LiveItemText liveItemText;
    private final ContentPacketAccess<ClientboundContainerSetContentPacket, ItemStack> contentAccess;
    private final MethodHandle mirror;

    private LiveItemTextRewrite(LiveItemText liveItemText, ContentPacketAccess<ClientboundContainerSetContentPacket, ItemStack> contentAccess,
                                MethodHandle mirror) {
        this.liveItemText = liveItemText;
        this.contentAccess = contentAccess;
        this.mirror = mirror;
    }

    /**
     * @return the rewriter, or null when the packets or the items of this server are not supported
     */
    public static @Nullable LiveItemTextRewrite forServer(@NotNull LiveItemText liveItemText) {
        ContentPacketAccess<ClientboundContainerSetContentPacket, ItemStack> contentAccess = ContentPacketAccess.forServer();
        MethodHandle mirror = findMirror();
        return contentAccess == null || mirror == null ? null : new LiveItemTextRewrite(liveItemText, contentAccess, mirror);
    }

    /**
     * The method reading a server item without a copy was renamed in 26.3.
     */
    private static @Nullable MethodHandle findMirror() {
        MethodType generic = MethodType.methodType(org.bukkit.inventory.ItemStack.class, ItemStack.class);
        for (Class<?> returned : List.of(org.bukkit.inventory.ItemStack.class, CraftItemStack.class)) {
            String name = returned == CraftItemStack.class ? "asCraftMirror" : "asBukkitMirror";
            try {
                return MethodHandles.lookup().findStatic(CraftItemStack.class, name, MethodType.methodType(returned, ItemStack.class)).asType(generic);
            } catch (NoSuchMethodException | IllegalAccessException ignored) {
            }
        }
        return null;
    }

    @Override
    public Packet<?> rewrite(@NotNull UUID playerUniqueId, @NotNull Packet<?> packet) {
        if (!this.liveItemText.isShownTo(playerUniqueId)) return packet;

        if (packet instanceof ClientboundContainerSetContentPacket content) {
            return this.rewriteContent(playerUniqueId, content);
        }
        if (packet instanceof ClientboundContainerSetSlotPacket slot) {
            ItemStack shown = this.shown(playerUniqueId, slot.getItem());
            return shown == null ? packet : new ClientboundContainerSetSlotPacket(slot.getContainerId(), slot.getStateId(), slot.getSlot(), shown);
        }
        if (packet instanceof ClientboundSetPlayerInventoryPacket playerSlot) {
            ItemStack shown = this.shown(playerUniqueId, playerSlot.contents());
            return shown == null ? packet : new ClientboundSetPlayerInventoryPacket(playerSlot.slot(), shown);
        }
        if (packet instanceof ClientboundSetCursorItemPacket cursor) {
            ItemStack shown = this.shown(playerUniqueId, cursor.contents());
            return shown == null ? packet : new ClientboundSetCursorItemPacket(shown);
        }
        return packet;
    }

    private Packet<?> rewriteContent(UUID playerUniqueId, ClientboundContainerSetContentPacket packet) {
        ContentPacketAccess<ClientboundContainerSetContentPacket, ItemStack> access = this.contentAccess;
        List<ItemStack> items = access.items(packet);
        List<ItemStack> rewritten = null;
        for (int index = 0; index < items.size(); index++) {
            ItemStack shown = this.shown(playerUniqueId, items.get(index));
            if (shown == null) continue;
            if (rewritten == null) rewritten = new ArrayList<>(items);
            rewritten.set(index, shown);
        }
        ItemStack carried = this.shown(playerUniqueId, access.carriedItem(packet));
        if (rewritten == null && carried == null) return packet;
        return access.create(access.containerId(packet), access.stateId(packet), rewritten == null ? items : rewritten,
                carried == null ? access.carriedItem(packet) : carried);
    }

    private @Nullable ItemStack shown(UUID playerUniqueId, ItemStack itemStack) {
        if (itemStack.isEmpty()) return null;
        org.bukkit.inventory.ItemStack mirrored;
        try {
            mirrored = (org.bukkit.inventory.ItemStack) this.mirror.invokeExact(itemStack);
        } catch (Throwable throwable) {
            throw new IllegalStateException(throwable);
        }
        org.bukkit.inventory.ItemStack shown = this.liveItemText.shown(playerUniqueId, mirrored);
        return shown == null ? null : CraftItemStack.asNMSCopy(shown);
    }
}
