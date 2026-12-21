package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.saved.LeaveReason;
import fr.maxlego08.menu.players.inventory.ZClearedInventoryService;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What staff can do with what zMenu kept for a player ({@code /zm inventory}), and the recovery files written when
 * something goes out of the ordinary.
 */
public class ClearedInventoryRecoveryTest extends MenuRuntimeTestBase {

    private ZClearedInventoryService service;

    @BeforeEach
    public void service() {
        this.service = (ZClearedInventoryService) plugin.getClearedInventoryService();
    }

    private static int count(Player player, Material material) {
        int total = 0;
        for (ItemStack itemStack : player.getInventory().getContents()) {
            if (itemStack != null && itemStack.getType() == material) total += itemStack.getAmount();
        }
        return total;
    }

    private PlayerMock playerWithDirt() {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItem(2, new ItemStack(Material.DIRT, 12));
        return player;
    }

    private List<File> recoveryFiles(Player player, String event) {
        server.getScheduler().waitAsyncTasksFinished();
        File folder = new File(plugin.getDataFolder(), "recovery");
        File[] files = folder.listFiles((dir, name) -> name.startsWith(player.getUniqueId().toString()) && name.endsWith("-" + event + ".yml"));
        return files == null ? List.of() : List.of(files);
    }

    private List<File> awaitRecoveryFiles(Player player, String event) {
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(10);
        List<File> files = this.recoveryFiles(player, event);
        while (files.isEmpty() && System.nanoTime() < deadline) {
            try {
                Thread.sleep(20);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            }
            files = this.recoveryFiles(player, event);
        }
        return files;
    }

    /**
     * A crash recovery that finds the stored inventory still in place: the copy is kept aside, then given by staff.
     */
    private PlayerMock withSuspectedDuplicate() {
        PlayerMock player = this.playerWithDirt();
        this.service.enter(player, ClearInventoryMode.DEFAULT);
        player.getInventory().setItem(2, new ItemStack(Material.DIRT, 12));
        this.service.leave(player, LeaveReason.RECOVERY);
        return player;
    }

    @Test
    public void inspectShowsEverythingKept() {
        PlayerMock player = this.withSuspectedDuplicate();
        this.service.enter(player, ClearInventoryMode.DEFAULT);

        ZClearedInventoryService.Inspection inspection = this.service.inspect(player);

        assertTrue(inspection.emptied().isPresent());
        assertEquals(1, inspection.emptied().get().slots().size());
        assertEquals(1, inspection.setAside().size());
        assertEquals(1, inspection.setAside().values().iterator().next());
        assertEquals(0, inspection.pending());
        assertEquals(0, inspection.quarantined());
    }

    @Test
    public void aCopyKeptAsideIsGivenOnceByStaff() {
        PlayerMock player = this.withSuspectedDuplicate();
        assertEquals(12, count(player, Material.DIRT));

        ZClearedInventoryService.Restored restored = this.service.restoreSetAside(player);
        ZClearedInventoryService.Restored again = this.service.restoreSetAside(player);

        assertEquals(1, restored.given());
        assertEquals(0, again.given(), "the copy is gone once given");
        assertEquals(24, count(player, Material.DIRT));
        assertTrue(this.service.inspect(player).setAside().isEmpty());
    }

    @Test
    public void quarantinedItemsThatCanBeReadAgainAreGivenTheOthersStay() {
        PlayerMock player = this.player();
        player.getInventory().clear();
        NamespacedKey key = new NamespacedKey(plugin, "quarantined_items");
        player.getPersistentDataContainer().set(key, PersistentDataType.LIST.byteArrays(),
                List.of(new ItemStack(Material.EMERALD, 5).serializeAsBytes(), new byte[]{9, 9, 9}));

        ZClearedInventoryService.Restored restored = this.service.restoreQuarantine(player);

        assertEquals(1, restored.given());
        assertEquals(1, restored.unreadable());
        assertEquals(5, count(player, Material.EMERALD));
        assertEquals(1, Objects.requireNonNull(player.getPersistentDataContainer().get(key, PersistentDataType.LIST.byteArrays())).size());
    }

    @Test
    public void claimGivesThePendingItemsThatFit() {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getPersistentDataContainer().set(new NamespacedKey(plugin, "pending_items"), PersistentDataType.LIST.byteArrays(),
                List.of(new ItemStack(Material.DIAMOND, 7).serializeAsBytes()));

        ZClearedInventoryService.Restored restored = this.service.claim(player);

        assertEquals(1, restored.given());
        assertEquals(0, restored.pending());
        assertEquals(7, count(player, Material.DIAMOND));
        assertEquals(0, this.service.inspect(player).pending());
    }

    @Test
    public void aStashedItemStillInItsSlotAfterACrashIsKeptAsideNotGivenTwice() {
        PlayerMock player = this.playerWithDirt();
        this.service.stash(player, 2, new ItemStack(Material.DIRT, 12));

        this.service.leave(player, LeaveReason.RECOVERY);

        assertEquals(12, count(player, Material.DIRT));
        assertEquals(1, this.service.inspect(player).setAside().size());
        assertEquals(1, this.awaitRecoveryFiles(player, "suspected-duplicate").size());
    }

    @Test
    public void aStashedItemNoLongerInItsSlotAfterACrashIsGivenBack() {
        PlayerMock player = this.playerWithDirt();
        this.service.stash(player, 2, new ItemStack(Material.DIRT, 12));
        player.getInventory().setItem(2, null);

        this.service.leave(player, LeaveReason.RECOVERY);

        assertEquals(12, count(player, Material.DIRT));
        assertTrue(this.service.inspect(player).setAside().isEmpty());
    }

    @Test
    public void crashRecoveriesAndCopiesKeptAsideAreWrittenToRecoveryFiles() throws IOException {
        PlayerMock player = this.withSuspectedDuplicate();

        List<File> crash = this.awaitRecoveryFiles(player, "crash-recovery");
        List<File> duplicate = this.awaitRecoveryFiles(player, "suspected-duplicate");

        assertEquals(1, crash.size());
        assertEquals(1, duplicate.size());
        String text = Files.readString(duplicate.getFirst().toPath());
        assertTrue(text.contains(player.getUniqueId().toString()));
        assertTrue(text.contains("kept-as"));
        assertTrue(text.contains("items:"), text);
    }

    @Test
    public void aNormalMenuWritesNoRecoveryFile() {
        PlayerMock player = this.playerWithDirt();
        this.service.enter(player, ClearInventoryMode.DEFAULT);
        this.service.leave(player, LeaveReason.CLOSED);

        assertTrue(this.recoveryFiles(player, "crash-recovery").isEmpty());
        assertFalse(new File(plugin.getDataFolder(), "recovery").exists()
                && Objects.requireNonNull(new File(plugin.getDataFolder(), "recovery").list((dir, name) -> name.startsWith(player.getUniqueId().toString()))).length > 0);
    }

    @Test
    public void aRecordThatCannotBeReadIsWrittenToARecoveryFile() {
        PlayerMock player = this.playerWithDirt();
        this.service.enter(player, ClearInventoryMode.DEFAULT);
        PersistentDataContainer data = player.getPersistentDataContainer();
        NamespacedKey recordKey = new NamespacedKey(plugin, "cleared_inventory");
        PersistentDataContainer record = data.get(recordKey, PersistentDataType.TAG_CONTAINER);
        record.set(new NamespacedKey(plugin, "version"), PersistentDataType.INTEGER, 99);
        data.set(recordKey, PersistentDataType.TAG_CONTAINER, record);

        this.service.state(player);

        assertEquals(1, this.awaitRecoveryFiles(player, "unreadable-record").size());
        assertEquals(-1, this.service.inspect(player).setAside().values().iterator().next(), "staff sees it cannot be read");
        assertEquals(0, this.service.restoreSetAside(player).given(), "and it is not given");
    }
}
