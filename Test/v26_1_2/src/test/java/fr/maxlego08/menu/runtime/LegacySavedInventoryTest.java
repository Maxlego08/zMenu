package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.common.utils.nms.ItemStackUtils;
import fr.maxlego08.menu.storage.ZStorageManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.net.InetAddress;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The inventories zMenu 1.1 saved in the {@code saved_inventories} table are given back when the player joins, once,
 * whatever the player data held when the server stopped: the inventory emptied by the menu, or the full one from
 * before it opened.
 */
public class LegacySavedInventoryTest extends MenuRuntimeTestBase {

    private static ZStorageManager storage() {
        return (ZStorageManager) plugin.getStorageManager();
    }

    private static int count(Player player, Material material) {
        int total = 0;
        for (ItemStack itemStack : player.getInventory().getContents()) {
            if (itemStack != null && itemStack.getType() == material) total += itemStack.getAmount();
        }
        return total;
    }

    private static String row(int slot, ItemStack itemStack) {
        return slot + ":" + ItemStackUtils.serializeItemStack(itemStack);
    }

    private static Optional<String> savedRow(UUID uniqueId) throws Exception {
        storage().flush();
        return storage().loadSavedInventory(uniqueId).get(5, TimeUnit.SECONDS);
    }

    /**
     * Joins like a real player: the pre-login event off the main thread, then the join.
     */
    private PlayerMock join(UUID uniqueId, String name, ItemStack... contents) throws Exception {
        CompletableFuture.runAsync(() -> server.getPluginManager().callEvent(
                new AsyncPlayerPreLoginEvent(name, InetAddress.getLoopbackAddress(), uniqueId))).get(10, TimeUnit.SECONDS);
        PlayerMock player = new PlayerMock(server, name, uniqueId);
        player.getInventory().clear();
        for (int slot = 0; slot < contents.length; slot++) {
            if (contents[slot] != null) player.getInventory().setItem(slot, contents[slot]);
        }
        server.addPlayer(player);
        this.ticks(3L);
        return player;
    }

    private UUID saveRow(String encoded) throws Exception {
        UUID uniqueId = UUID.randomUUID();
        storage().saveLegacyInventory(uniqueId, encoded);
        storage().flush();
        assertTrue(savedRow(uniqueId).isPresent(), "the row is written");
        return uniqueId;
    }

    @Test
    public void anEmptiedInventoryGetsItsItemsBackInTheirSlots() throws Exception {
        UUID uniqueId = this.saveRow(row(3, new ItemStack(Material.DIRT, 12)) + ";" + row(40, new ItemStack(Material.SHIELD)));

        PlayerMock player = this.join(uniqueId, "LegacyEmptied");

        assertEquals(Material.DIRT, player.getInventory().getItem(3).getType());
        assertEquals(12, count(player, Material.DIRT));
        assertEquals(Material.SHIELD, player.getInventory().getItemInOffHand().getType());
        assertTrue(savedRow(uniqueId).isEmpty(), "the row is deleted");
    }

    @Test
    public void aFullInventoryFromBeforeTheMenuIsNotGivenTwice() throws Exception {
        UUID uniqueId = this.saveRow(row(3, new ItemStack(Material.DIRT, 12)));

        PlayerMock player = this.join(uniqueId, "LegacyFull", null, null, null, new ItemStack(Material.DIRT, 12));

        assertEquals(12, count(player, Material.DIRT));
        assertTrue(savedRow(uniqueId).isEmpty());
    }

    @Test
    public void anItemInTheSlotKeepsItAndTheSavedItemGoesElsewhere() throws Exception {
        UUID uniqueId = this.saveRow(row(3, new ItemStack(Material.DIRT, 12)));

        PlayerMock player = this.join(uniqueId, "LegacyChanged", null, null, null, new ItemStack(Material.EMERALD, 2));

        assertEquals(Material.EMERALD, player.getInventory().getItem(3).getType());
        assertEquals(2, count(player, Material.EMERALD));
        assertEquals(12, count(player, Material.DIRT));
        assertTrue(savedRow(uniqueId).isEmpty());
    }

    @Test
    public void aRowReadAgainAfterAFailedDeleteIsNotGivenTwice() throws Exception {
        String row = row(3, new ItemStack(Material.DIRT, 12)) + ";" + row(4, new ItemStack(Material.EMERALD, 2));
        UUID uniqueId = this.saveRow(row);
        PlayerMock player = this.join(uniqueId, "LegacyTwice", null, null, null, new ItemStack(Material.STONE, 1));
        assertEquals(12, count(player, Material.DIRT));
        assertEquals(2, count(player, Material.EMERALD));

        player.disconnect();
        this.ticks(3L);
        storage().saveLegacyInventory(uniqueId, row);
        PlayerMock again = new PlayerMock(server, "LegacyTwice", uniqueId);
        again.getInventory().setContents(player.getInventory().getContents());
        player.getPersistentDataContainer().copyTo(again.getPersistentDataContainer(), true);
        CompletableFuture.runAsync(() -> server.getPluginManager().callEvent(
                new AsyncPlayerPreLoginEvent("LegacyTwice", InetAddress.getLoopbackAddress(), uniqueId))).get(10, TimeUnit.SECONDS);
        server.addPlayer(again);
        this.ticks(3L);

        assertEquals(12, count(again, Material.DIRT), "the dirt that went elsewhere is not given again");
        assertEquals(2, count(again, Material.EMERALD));
        assertTrue(savedRow(uniqueId).isEmpty(), "the row is deleted");
    }

    @Test
    public void anEntryThatCannotBeReadStaysInTheTable() throws Exception {
        UUID uniqueId = this.saveRow(row(3, new ItemStack(Material.DIRT, 12)) + ";7:bm90IGFuIGl0ZW0=");

        PlayerMock player = this.join(uniqueId, "LegacyBroken");

        assertEquals(12, count(player, Material.DIRT));
        assertEquals(Optional.of("7:bm90IGFuIGl0ZW0="), savedRow(uniqueId), "only the unreadable entry is kept");

        player.disconnect();
        this.ticks(3L);
        PlayerMock again = this.join(uniqueId, "LegacyBroken", player.getInventory().getContents());
        assertEquals(12, count(again, Material.DIRT), "joining again does not give the readable items twice");
    }
}
