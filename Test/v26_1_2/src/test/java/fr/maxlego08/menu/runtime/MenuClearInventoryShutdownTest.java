package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * C14 of {@code docs/clear-inventory-safety-plan.md}: stopping the server with a {@code clear-inventory} menu open gives
 * everything back. In its own class because it disables zMenu.
 */
public class MenuClearInventoryShutdownTest extends MenuRuntimeTestBase {

    private static int count(Player player, Material material) {
        int total = 0;
        for (ItemStack itemStack : player.getInventory().getContents()) {
            if (itemStack != null && itemStack.getType() == material) total += itemStack.getAmount();
        }
        return total;
    }

    @Test
    public void c14StoppingTheServerGivesEverythingBack() throws IOException {
        Configuration.enableAntiDupe = false;
        Menu menu = this.load("c14", "size: 9\nname: \"c14\"\nclear-inventory: true\nitems:\n  hand:\n    slot: 5\n" + item("GOLD_INGOT"));
        for (Button button : ((ContainerMenu) menu).getButtons()) {
            button.setPlayerInventory(true);
        }
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItem(0, new ItemStack(Material.DIRT, 12));
        player.getInventory().setItemInOffHand(new ItemStack(Material.SHIELD));

        this.open(player, menu);
        player.getInventory().addItem(new ItemStack(Material.EMERALD, 2));
        server.getPluginManager().disablePlugin(plugin);

        assertEquals(Material.SHIELD, player.getInventory().getItemInOffHand().getType());
        assertEquals(12, count(player, Material.DIRT));
        assertEquals(2, count(player, Material.EMERALD));
        assertEquals(0, count(player, Material.GOLD_INGOT));
    }
}
