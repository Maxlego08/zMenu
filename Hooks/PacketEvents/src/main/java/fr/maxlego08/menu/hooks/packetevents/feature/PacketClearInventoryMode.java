package fr.maxlego08.menu.hooks.packetevents.feature;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.inventory.hidden.HiddenClearInventoryMode;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

/**
 * {@code zmenu:packet_event}: the real items stay in the player inventory on the server and the client is shown an
 * empty one, through {@link HiddenInventoryFeature}.
 */
public final class PacketClearInventoryMode extends HiddenClearInventoryMode {

    public static final Key KEY = ZMenuKeys.key("packet_event");

    public PacketClearInventoryMode(@NotNull HiddenInventoryFeature feature) {
        super(KEY, feature);
    }
}
