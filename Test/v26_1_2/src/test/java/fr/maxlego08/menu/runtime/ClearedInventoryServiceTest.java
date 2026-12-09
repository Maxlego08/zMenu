package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.saved.ClearedInventory;
import fr.maxlego08.menu.api.menu.saved.ClearedInventoryService;
import fr.maxlego08.menu.api.menu.saved.LeaveReason;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.ShulkerBox;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ClearedInventoryService}: what is taken out is given back exactly once, in its slot, even when it no longer
 * fits or can no longer be read.
 */
public class ClearedInventoryServiceTest extends MenuRuntimeTestBase {

    private ClearedInventoryService service;

    @BeforeEach
    public void service() {
        this.service = plugin.getClearedInventoryService();
    }

    private static int count(Player player, Material material) {
        int total = 0;
        for (ItemStack itemStack : player.getInventory().getContents()) {
            if (itemStack != null && itemStack.getType() == material) total += itemStack.getAmount();
        }
        return total;
    }

    private static ItemStack fancy(Material material, int amount, String name) {
        ItemStack itemStack = new ItemStack(material, amount);
        itemStack.editMeta(meta -> {
            meta.displayName(Component.text(name));
            meta.lore(List.of(Component.text("line of " + name)));
        });
        itemStack.addUnsafeEnchantment(Enchantment.SHARPNESS, 3);
        return itemStack;
    }

    private PlayerMock emptyPlayer() {
        PlayerMock player = this.player();
        player.getInventory().clear();
        return player;
    }

    @Test
    public void everySlotAndTheOffHandComeBackIdentical() {
        PlayerMock player = this.emptyPlayer();
        PlayerInventory inventory = player.getInventory();
        ItemStack[] expected = new ItemStack[41];
        for (int slot = 0; slot < 36; slot++) {
            expected[slot] = fancy(slot % 2 == 0 ? Material.DIAMOND_SWORD : Material.EMERALD, slot % 2 == 0 ? 1 : slot + 1, "item " + slot);
            inventory.setItem(slot, expected[slot].clone());
        }
        expected[40] = fancy(Material.SHIELD, 1, "off hand");
        inventory.setItem(40, expected[40].clone());
        inventory.setItem(39, new ItemStack(Material.DIAMOND_HELMET));

        this.service.enter(player, ClearInventoryMode.DEFAULT);

        for (int slot = 0; slot < 36; slot++) assertTrue(inventory.getItem(slot) == null || inventory.getItem(slot).isEmpty(), "slot " + slot + " is emptied");
        assertTrue(inventory.getItemInOffHand().isEmpty(), "the off-hand is emptied");
        assertEquals(Material.DIAMOND_HELMET, inventory.getItem(39).getType(), "armor is never touched");
        ClearedInventory state = this.service.state(player).orElseThrow();
        assertEquals(37, state.slots().size());
        assertTrue(state.stored());

        this.service.leave(player, LeaveReason.CLOSED);

        for (int slot : new int[]{0, 1, 17, 35, 40}) {
            ItemStack actual = inventory.getItem(slot);
            assertNotNull(actual, "slot " + slot);
            assertTrue(expected[slot].isSimilar(actual), "slot " + slot + " is the same item");
            assertEquals(expected[slot].getAmount(), actual.getAmount(), "slot " + slot + " amount");
        }
        assertEquals(Material.DIAMOND_HELMET, inventory.getItem(39).getType());
        assertTrue(this.service.state(player).isEmpty());
    }

    @Test
    public void aFullShulkerBoxComesBackWithEverythingInside() {
        PlayerMock player = this.emptyPlayer();
        ItemStack shulker = new ItemStack(Material.SHULKER_BOX);
        shulker.editMeta(BlockStateMeta.class, meta -> {
            ShulkerBox box = (ShulkerBox) meta.getBlockState();
            for (int slot = 0; slot < 27; slot++) {
                box.getInventory().setItem(slot, fancy(slot % 2 == 0 ? Material.DIAMOND_SWORD : Material.DIAMOND, slot % 2 == 0 ? 1 : 64, "inside " + slot));
            }
            meta.setBlockState(box);
            meta.displayName(Component.text("full box"));
        });
        player.getInventory().setItem(7, shulker.clone());

        this.service.enter(player, ClearInventoryMode.DEFAULT);
        assertTrue(player.getInventory().getItem(7) == null || player.getInventory().getItem(7).isEmpty());
        this.service.leave(player, LeaveReason.CLOSED);

        ItemStack back = player.getInventory().getItem(7);
        assertNotNull(back);
        assertTrue(shulker.isSimilar(back), "the box and everything inside are the same");
        ShulkerBox box = (ShulkerBox) ((BlockStateMeta) back.getItemMeta()).getBlockState();
        assertEquals(13 * 64, java.util.Arrays.stream(box.getInventory().getContents()).filter(item -> item != null && item.getType() == Material.DIAMOND).mapToInt(ItemStack::getAmount).sum());
    }

    @Test
    public void leavingTwiceGivesTheItemsOnce() {
        PlayerMock player = this.emptyPlayer();
        player.getInventory().setItem(4, new ItemStack(Material.DIRT, 12));

        this.service.enter(player, ClearInventoryMode.DEFAULT);
        this.service.leave(player, LeaveReason.CLOSED);
        this.service.leave(player, LeaveReason.CLOSED);
        this.service.leave(player, LeaveReason.RECOVERY);

        assertEquals(12, count(player, Material.DIRT));
    }

    @Test
    public void enteringAgainWithTheSameModeKeepsTheFirstCopy() {
        PlayerMock player = this.emptyPlayer();
        player.getInventory().setItem(4, new ItemStack(Material.DIRT, 12));

        this.service.enter(player, ClearInventoryMode.DEFAULT);
        player.getInventory().addItem(new ItemStack(Material.EMERALD, 2));
        this.service.enter(player, ClearInventoryMode.DEFAULT);
        this.service.leave(player, LeaveReason.CLOSED);

        assertEquals(12, count(player, Material.DIRT));
        assertEquals(2, count(player, Material.EMERALD));
    }

    @Test
    public void whatDoesNotFitIsPendingAndGivenBackLater() {
        PlayerMock player = this.emptyPlayer();
        for (int slot = 0; slot < 3; slot++) player.getInventory().setItem(slot, new ItemStack(Material.DIRT, 64));

        this.service.enter(player, ClearInventoryMode.DEFAULT);
        for (int slot = 0; slot < 41; slot++) player.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
        this.service.leave(player, LeaveReason.CLOSED);

        assertEquals(3 * 64, count(player, Material.DIRT), "the stored items are back in their slots");
        int kept = count(player, Material.STONE);
        assertTrue(kept < 41 * 64, "some stone did not fit");
        assertEquals(0, player.getWorld().getEntities().stream().filter(entity -> entity instanceof org.bukkit.entity.Item).count(), "nothing is dropped");

        player.getInventory().clear();
        int left = this.service.givePending(player);

        assertEquals(0, left);
        assertEquals(41 * 64 - kept, count(player, Material.STONE), "the pending items came back, all of them");
    }

    @Test
    public void anItemThatCannotBeReadIsKeptAside() {
        PlayerMock player = this.emptyPlayer();
        player.getInventory().setItem(2, new ItemStack(Material.DIRT, 12));
        this.service.enter(player, ClearInventoryMode.DEFAULT);

        PersistentDataContainer data = player.getPersistentDataContainer();
        NamespacedKey recordKey = new NamespacedKey(plugin, "cleared_inventory");
        PersistentDataContainer record = data.get(recordKey, PersistentDataType.TAG_CONTAINER);
        assertNotNull(record);
        record.set(new NamespacedKey(plugin, "slots"), PersistentDataType.INTEGER_ARRAY, new int[]{2, 7});
        byte[] dirt = record.get(new NamespacedKey(plugin, "items"), PersistentDataType.LIST.byteArrays()).getFirst();
        record.set(new NamespacedKey(plugin, "items"), PersistentDataType.LIST.byteArrays(), List.of(dirt, new byte[]{1, 2, 3}));
        data.set(recordKey, PersistentDataType.TAG_CONTAINER, record);

        this.service.leave(player, LeaveReason.CLOSED);

        assertEquals(12, count(player, Material.DIRT));
        List<byte[]> quarantined = data.get(new NamespacedKey(plugin, "quarantined_items"), PersistentDataType.LIST.byteArrays());
        assertNotNull(quarantined);
        assertEquals(1, quarantined.size());
        assertTrue(this.service.state(player).isEmpty());
    }

    @Test
    public void aRecordOfAnUnknownVersionIsKeptAsideAndNeverGuessed() {
        PlayerMock player = this.emptyPlayer();
        player.getInventory().setItem(2, new ItemStack(Material.DIRT, 12));
        this.service.enter(player, ClearInventoryMode.DEFAULT);

        PersistentDataContainer data = player.getPersistentDataContainer();
        NamespacedKey recordKey = new NamespacedKey(plugin, "cleared_inventory");
        PersistentDataContainer record = data.get(recordKey, PersistentDataType.TAG_CONTAINER);
        record.set(new NamespacedKey(plugin, "version"), PersistentDataType.INTEGER, 99);
        data.set(recordKey, PersistentDataType.TAG_CONTAINER, record);

        Optional<ClearedInventory> state = this.service.state(player);

        assertTrue(state.isEmpty());
        assertFalse(data.has(recordKey));
        assertTrue(data.getKeys().stream().anyMatch(key -> key.getKey().startsWith("unreadable_inventory_")), data.getKeys().toString());
        assertEquals(0, count(player, Material.DIRT), "nothing is given from a record that cannot be trusted");
    }

    @Test
    public void afterACrashAnInventoryStillInPlaceIsKeptAsideNotGivenAgain() {
        PlayerMock player = this.emptyPlayer();
        player.getInventory().setItem(2, new ItemStack(Material.DIRT, 12));
        player.getInventory().setItem(5, new ItemStack(Material.EMERALD, 3));
        this.service.enter(player, ClearInventoryMode.DEFAULT);
        player.getInventory().setItem(2, new ItemStack(Material.DIRT, 12));
        player.getInventory().setItem(5, new ItemStack(Material.EMERALD, 3));

        this.service.leave(player, LeaveReason.RECOVERY);

        assertEquals(12, count(player, Material.DIRT));
        assertEquals(3, count(player, Material.EMERALD));
        assertNull(this.service.state(player).orElse(null));
        assertTrue(player.getPersistentDataContainer().getKeys().stream().anyMatch(key -> key.getKey().startsWith("suspected_duplicate_")), "the copy is kept, not deleted");
    }

    @Test
    public void afterACrashAnItemTheSameAsAStoredOneIsKept() {
        PlayerMock player = this.emptyPlayer();
        player.getInventory().setItem(2, new ItemStack(Material.DIRT, 12));
        player.getInventory().setItem(5, new ItemStack(Material.EMERALD, 3));
        this.service.enter(player, ClearInventoryMode.DEFAULT);
        player.getInventory().setItem(2, new ItemStack(Material.DIRT, 12));

        this.service.leave(player, LeaveReason.RECOVERY);

        assertEquals(24, count(player, Material.DIRT), "the dirt got in the menu is not taken for the stored dirt");
        assertEquals(3, count(player, Material.EMERALD));
    }
}
