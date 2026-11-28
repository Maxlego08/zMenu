package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.saved.InventoriesPlayer;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.registry.Registries;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code clear-inventory-type} picks a {@link ClearInventoryMode} from its registry.
 */
public class MenuClearInventoryModeTest extends MenuRuntimeTestBase {

    @Test
    public void aMenuWithoutATypeUsesTheDefaultMode() throws IOException {
        Menu menu = this.load("mode_none", "size: 9\nname: \"None\"\nclear-inventory: true\n");

        assertSame(ClearInventoryMode.DEFAULT, ((ContainerMenu) menu).getClearInventoryMode());
    }

    @Test
    public void anUnregisteredTypeFallsBackToTheDefaultMode() throws IOException {
        Menu menu = this.load("mode_unknown", "size: 9\nname: \"Unknown\"\nclear-inventory: true\nclear-inventory-type: PACKET_EVENT\n");

        assertSame(ClearInventoryMode.DEFAULT, ((ContainerMenu) menu).getClearInventoryMode(),
                "without PacketEvents, packet_event is not registered");
    }

    @Test
    public void aRegisteredModeEmptiesAndRestoresTheInventory() throws IOException {
        RecordingMode mode = new RecordingMode();
        this.manager.getRegistries().writable(Registries.CLEAR_INVENTORY_MODE).register("test", mode);

        Menu menu = this.load("mode_custom", "size: 9\nname: \"Custom\"\nclear-inventory: true\nclear-inventory-type: zmenu:recording\n");
        assertSame(mode, ((ContainerMenu) menu).getClearInventoryMode());

        PlayerMock player = this.player();
        player.getInventory().setItem(3, new ItemStack(Material.DIAMOND));
        this.open(player, menu);

        assertTrue(mode.hidden.contains(3), "the mode empties the slots when the menu opens");
        assertEquals(Material.DIAMOND, player.getInventory().getItem(3).getType(), "a mode that does not store leaves the real item");

        this.leave(player);

        assertEquals(1, mode.restored);
    }

    private static final class RecordingMode implements ClearInventoryMode {

        private final List<Integer> hidden = new ArrayList<>();
        private int restored;

        @Override
        public @NotNull Key key() {
            return ZMenuKeys.key("recording");
        }

        @Override
        public boolean storesInventory() {
            return false;
        }

        @Override
        public void hideSlot(@NotNull Player player, int slot) {
            this.hidden.add(slot);
        }

        @Override
        public void clearButtonSlot(@NotNull Player player, int slot) {
        }

        @Override
        public void restore(@NotNull Player player, @NotNull InventoriesPlayer inventories) {
            this.restored++;
            inventories.clearInventorie(player.getUniqueId());
        }
    }
}
