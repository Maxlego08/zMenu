package fr.maxlego08.menu.runtime;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@code on-click} mechanic of a custom item.
 */
public class OnClickMechanicTest extends ItemClickTestBase {

    @TempDir
    Path folder;

    private PlayerMock playerWith(String id, String options) throws IOException {
        Path file = this.folder.resolve(id + ".yml");
        Files.writeString(file, id + ":\n  material: BLAZE_ROD\n  name: \"Wand\"\n  mechanics:\n    on-click:\n" + options.indent(6)
                + "      actions:\n        - type: message\n          messages: [\"" + id + " used\"]\n");
        plugin.getItemManager().loadCustomItem(file.toFile());
        PlayerMock player = this.player();
        player.getInventory().clear();
        plugin.getItemManager().giveItem(player, id);
        messages(player);
        return player;
    }

    private static ItemStack wand(PlayerMock player) {
        return player.getInventory().getItem(0);
    }

    private static long uses(PlayerMock player) {
        return messages(player).stream().filter(message -> message.contains("used")).count();
    }

    @Test
    public void onlyItsClicksRunTheActions() throws IOException {
        PlayerMock player = this.playerWith("wand_types", "click-types: [RIGHT, SHIFT_LEFT]");
        rightClick(player, wand(player));
        assertEquals(1, uses(player));
        click(player, Action.LEFT_CLICK_AIR, wand(player), EquipmentSlot.HAND);
        assertEquals(0, uses(player));
        this.ticks(2L);
        player.setSneaking(true);
        click(player, Action.LEFT_CLICK_AIR, wand(player), EquipmentSlot.HAND);
        assertEquals(1, uses(player));
    }

    @Test
    public void theTargetIsRead() throws IOException {
        PlayerMock player = this.playerWith("wand_target", "click-target: block");
        rightClick(player, wand(player));
        assertEquals(0, uses(player));
        click(player, Action.RIGHT_CLICK_BLOCK, wand(player), EquipmentSlot.HAND);
        assertEquals(1, uses(player));
    }

    @Test
    public void theOffHandDoesNothing() throws IOException {
        PlayerMock player = this.playerWith("wand_offhand", "click-target: both");
        click(player, Action.RIGHT_CLICK_AIR, wand(player), EquipmentSlot.OFF_HAND);
        assertEquals(0, uses(player));
        click(player, Action.RIGHT_CLICK_AIR, wand(player), EquipmentSlot.HAND);
        click(player, Action.RIGHT_CLICK_AIR, wand(player), EquipmentSlot.OFF_HAND);
        assertEquals(1, uses(player));
    }

    @Test
    public void theHandIsRead() throws IOException {
        PlayerMock player = this.playerWith("wand_off", "hand: off");
        click(player, Action.RIGHT_CLICK_AIR, wand(player), EquipmentSlot.HAND);
        assertEquals(0, uses(player));
        click(player, Action.RIGHT_CLICK_AIR, wand(player), EquipmentSlot.OFF_HAND);
        assertEquals(1, uses(player));
    }

    @Test
    public void theKeysOfOpenWithItemAreReadToo() throws IOException {
        PlayerMock player = this.playerWith("wand_keys", "clicks: LEFT\ntarget: air");
        rightClick(player, wand(player));
        this.ticks(2L);
        click(player, Action.LEFT_CLICK_BLOCK, wand(player), EquipmentSlot.HAND);
        assertEquals(0, uses(player));
        click(player, Action.LEFT_CLICK_AIR, wand(player), EquipmentSlot.HAND);
        assertEquals(1, uses(player));
    }

    @Test
    public void anEntityIsATarget() throws IOException {
        for (String target : List.of("both", "entity")) {
            PlayerMock player = this.playerWith("wand_" + target, "click-target: " + target);
            player.getInventory().setItemInMainHand(wand(player).clone());
            new PlayerInteractEntityEvent(player, player.getWorld().spawnEntity(player.getLocation(), EntityType.COW), EquipmentSlot.HAND).callEvent();
            assertEquals(target.equals("entity") ? 1 : 0, uses(player), target);
        }
    }

    @Test
    public void theClickIsOnlyCancelledWhenAsked() throws IOException {
        PlayerMock player = this.playerWith("wand_free", "cancel-event: false");
        assertFalse(isItemDenied(click(player, Action.RIGHT_CLICK_BLOCK, wand(player), EquipmentSlot.HAND)));
        player = this.playerWith("wand_cancel", "cancel-event: true\ncooldown: 60");
        assertTrue(isItemDenied(click(player, Action.RIGHT_CLICK_BLOCK, wand(player), EquipmentSlot.HAND)));
        this.ticks(2L);
        assertTrue(isItemDenied(click(player, Action.RIGHT_CLICK_BLOCK, wand(player), EquipmentSlot.HAND)), "during the cooldown too");
        assertEquals(1, uses(player));
    }

    @Test
    public void aDeniedClickDoesNothing() throws IOException {
        PlayerMock player = this.playerWith("wand_denied", "cooldown: 60");
        PlayerInteractEvent denied = event(player, Action.RIGHT_CLICK_BLOCK, wand(player), EquipmentSlot.HAND);
        denied.setCancelled(true);
        denied.callEvent();
        assertEquals(0, uses(player));

        PlayerInteractEvent blockOnly = event(player, Action.RIGHT_CLICK_BLOCK, wand(player), EquipmentSlot.HAND);
        blockOnly.setUseInteractedBlock(Event.Result.DENY);
        blockOnly.callEvent();
        assertEquals(1, uses(player), "the block is denied, not the item, and no cooldown started");
    }

    @Test
    public void theCooldownStartsWhenThePlayerIsAccepted() throws IOException {
        PlayerMock player = this.playerWith("wand_cooldown", """
                cooldown: 60
                click-requirements:
                  permission:
                    requirements:
                      - type: permission
                        permission: "wand.use"
                    deny:
                      - type: message
                        messages: ["refused"]
                """);
        for (int click = 0; click < 2; click++) {
            rightClick(player, wand(player));
            assertEquals(List.of("refused"), messages(player), "told at every click");
            this.ticks(2L);
        }

        player.addAttachment(plugin, "wand.use", true);
        rightClick(player, wand(player));
        assertEquals(1, uses(player), "the refused clicks started no cooldown");
        this.ticks(2L);
        rightClick(player, wand(player));
        assertTrue(messages(player).isEmpty(), "waiting");
    }

    @Test
    public void theCooldownIsOfOnePlayerAndOneItem() throws IOException {
        PlayerMock first = this.playerWith("wand_first", "cooldown: 60");
        PlayerMock second = this.playerWith("wand_second", "cooldown: 60");
        rightClick(first, wand(first));
        assertEquals(1, uses(first));
        rightClick(second, wand(first));
        assertEquals(1, uses(second));
        this.ticks(2L);
        rightClick(second, wand(second));
        assertEquals(1, uses(second));
    }

    @Test
    public void anItemTaggedWithSomethingElseIsIgnored() throws IOException {
        PlayerMock player = this.playerWith("wand_tag", "cooldown: 0");
        ItemStack strange = new ItemStack(Material.BLAZE_ROD);
        strange.editPersistentDataContainer(container -> container.set(new NamespacedKey(plugin, "item-id"), PersistentDataType.INTEGER, 5));
        rightClick(player, strange);
        assertFalse(plugin.getItemManager().isCustomItem(strange));
        assertEquals(0, uses(player));
        assertTrue(plugin.getItemManager().isCustomItem(wand(player)));
    }
}
