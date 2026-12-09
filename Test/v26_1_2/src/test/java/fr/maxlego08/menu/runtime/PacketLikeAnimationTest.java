package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.animation.slot.order.RandomSlotAnimation;
import fr.maxlego08.menu.api.animation.slot.settings.SlotAnimationGroup;
import fr.maxlego08.menu.api.animation.slot.settings.SlotAnimationSettings;
import fr.maxlego08.menu.api.animation.slot.settings.idle.ButtonIdleAnimation;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.PlacedItem;
import fr.maxlego08.menu.api.registry.Registries;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A menu that only hides the player inventory (like {@code PACKET_EVENT}), with buttons over real items and open and
 * idle animations on them: the real items must never be touched, on the server, while the animations play or after.
 * The listener cancels the real writes of player inventory buttons like {@code PacketInventoryBridge} does.
 */
public class PacketLikeAnimationTest extends MenuRuntimeTestBase {

    private final MenuListener packetLike = new MenuListener() {
        @Override
        public boolean onPlaceItem(@NotNull MenuView view, @NotNull PlacedItem item, boolean antiDupe) {
            return view.getClearInventoryMode() instanceof HidingMode && item.isInPlayerInventory();
        }

        @Override
        public boolean onUpdateItem(@NotNull MenuView view, @NotNull PlacedItem item) {
            return view.getClearInventoryMode() instanceof HidingMode && item.isInPlayerInventory();
        }

        @Override
        public boolean onAnimatePlayerSlot(@NotNull MenuView view, int slot, @Nullable ItemStack itemStack) {
            if (!(view.getClearInventoryMode() instanceof HidingMode)) return false;
            PacketLikeAnimationTest.this.drawn.computeIfAbsent(slot, key -> new ArrayList<>()).add(itemStack == null ? Material.AIR : itemStack.getType());
            return true;
        }
    };

    private final Map<Integer, List<Material>> drawn = new HashMap<>();

    @BeforeEach
    public void register() {
        if (!this.manager.getRegistries().registry(Registries.CLEAR_INVENTORY_MODE).contains(HidingMode.KEY)) {
            this.manager.getRegistries().writable(Registries.CLEAR_INVENTORY_MODE).register("test", new HidingMode());
        }
        this.manager.registerInventoryListener(this.packetLike);
    }

    @AfterEach
    public void unregister() {
        this.manager.unregisterInventoryListener(this.packetLike);
    }

    /**
     * MockBukkit cannot cancel a Paper task: when one animation ends, its stop fails half-way and leaves its slots
     * owned, which would freeze the other. So each test plays one kind of animation.
     */
    private Menu animatedMenu(String name, boolean openAnimation, boolean idleAnimation) throws IOException {
        Menu loaded = this.load(name, "size: 27\nname: \"a\"\nclear-inventory: true\nclear-inventory-type: zmenu:packet_like\n"
                + "items:\n"
                + "  top:\n    slot: 11\n" + item("AMETHYST_SHARD")
                + "  gold:\n    slot: 0\n" + item("GOLD_INGOT")
                + "  cycling:\n    slot: 2\n" + item("GOLD_INGOT"));
        File file = loaded.getFile();
        List<MenuItem> frames = new ArrayList<>();
        for (Material material : List.of(Material.GOLD_INGOT, Material.DIAMOND, Material.EMERALD)) {
            frames.add(plugin.getItemStackService().load(file, Map.of("material", material.name())));
        }
        for (Button button : ((ContainerMenu) loaded).getButtons()) {
            if (button.getSlot() == 0 || button.getSlot() == 2) button.setPlayerInventory(true);
            if (button.getSlot() == 2 && idleAnimation) button.setIdleAnimation(ButtonIdleAnimation.of(frames, 100, true, false));
        }
        if (!openAnimation) return loaded;
        return ((ContainerMenu) loaded).toBuilder()
                .openAnimation(new SlotAnimationSettings(new SlotAnimationGroup(new RandomSlotAnimation(), 100, 1, 0), false))
                .build();
    }

    private PlayerMock playerWithRealItems() {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItem(0, new ItemStack(Material.DIRT, 64));
        player.getInventory().setItem(2, new ItemStack(Material.STONE, 32));
        return player;
    }

    private void playFor(PlayerMock player, Menu menu, int ticks) {
        this.manager.open(player, menu, 1);
        this.tick(2L);
        assertRealItemsUntouched(player, "right after the opening");
        for (int tick = 0; tick < ticks; tick += 5) {
            this.tick(5L);
            assertRealItemsUntouched(player, "during the animation (tick " + tick + ")");
        }
        try {
            player.openInventory(server.createInventory(null, 9));
        } catch (RuntimeException exception) {
            ignoreUnimplemented(exception);
        }
        this.tick(3L);
        assertRealItemsUntouched(player, "after closing");
    }

    private static void assertRealItemsUntouched(Player player, String when) {
        ItemStack slot0 = player.getInventory().getItem(0);
        ItemStack slot2 = player.getInventory().getItem(2);
        assertEquals(Material.DIRT, slot0 == null ? Material.AIR : slot0.getType(), "slot 0 " + when);
        assertEquals(64, slot0 == null ? 0 : slot0.getAmount(), "slot 0 amount " + when);
        assertEquals(Material.STONE, slot2 == null ? Material.AIR : slot2.getType(), "slot 2 " + when);
        assertEquals(32, slot2 == null ? 0 : slot2.getAmount(), "slot 2 amount " + when);
    }

    @Test
    public void theOpenAnimationRevealsTheButtonsNotTheHiddenRealItems() throws IOException {
        PlayerMock player = this.playerWithRealItems();

        this.playFor(player, this.animatedMenu("packet_anim_open", true, false), 40);

        List<Material> slot0 = this.drawn.getOrDefault(0, List.of());
        List<Material> slot2 = this.drawn.getOrDefault(2, List.of());
        assertTrue(slot0.contains(Material.GOLD_INGOT), "slot 0 is revealed with its button: " + slot0);
        assertTrue(slot2.contains(Material.GOLD_INGOT), "slot 2 is revealed with its button: " + slot2);
        assertFalse(slot0.contains(Material.DIRT) || slot2.contains(Material.STONE), "the hidden real items are never drawn: " + this.drawn);
    }

    @Test
    public void theIdleAnimationDrawsItsFramesOverTheHiddenSlot() throws IOException {
        PlayerMock player = this.playerWithRealItems();

        this.playFor(player, this.animatedMenu("packet_anim_idle", false, true), 40);

        List<Material> slot2 = this.drawn.getOrDefault(2, List.of());
        assertTrue(slot2.contains(Material.DIAMOND) && slot2.contains(Material.EMERALD), "the frames are drawn over slot 2: " + slot2);
        assertFalse(slot2.contains(Material.STONE), "the hidden stone is never drawn: " + slot2);
    }

    /**
     * One tick every 50 milliseconds, like a server: the open animation times its steps with the clock, not in ticks.
     * MockBukkit does not implement cancelling a Paper scheduled task, which the animation timers do when they end:
     * that one failure is ignored, the rest of the tick still runs.
     */
    private void tick(long ticks) {
        for (long index = 0; index < ticks; index++) {
            try {
                Thread.sleep(50L);
                this.ticks(1L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            } catch (RuntimeException exception) {
                ignoreUnimplemented(exception);
            }
        }
    }

    private static void ignoreUnimplemented(RuntimeException exception) {
        if (!exception.getClass().getSimpleName().equals("UnimplementedOperationException")) throw exception;
    }

    /**
     * Only hides the slots, like {@code zmenu:packet_event}.
     */
    private static final class HidingMode implements ClearInventoryMode {

        private static final Key KEY = ZMenuKeys.key("packet_like");

        @Override
        public @NotNull Key key() {
            return KEY;
        }

        @Override
        public boolean storesInventory() {
            return false;
        }

        @Override
        public void hideSlot(@NotNull Player player, int slot) {
        }

        @Override
        public void clearButtonSlot(@NotNull Player player, int slot) {
        }

        @Override
        public void reveal(@NotNull Player player) {
        }
    }
}
