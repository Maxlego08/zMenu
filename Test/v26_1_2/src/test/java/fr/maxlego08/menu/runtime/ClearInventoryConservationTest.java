package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.inventory.hidden.HiddenClearInventoryMode;
import fr.maxlego08.menu.inventory.hidden.HiddenInventoryBridge;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Random sequences of what happens to a player around {@code clear-inventory} menus, checking after every step that no
 * item was lost or duplicated: for each material, the real items of the inventory plus what zMenu keeps in the player
 * data (the emptied inventory, the items set aside, the pending items) are what the player owns. Menu items never stay
 * outside a menu, and nothing ends up in quarantine.
 *
 * <p>The seeds are {@code 1..zmenu.conservation.seeds} (default 1000, about 15 seconds; MockBukkit slows down slowly as
 * seeds go by, 10000 take about 20 minutes). Every player is disconnected once used, so the server does not fill up.
 * Deaths are not drawn: MockBukkit does not empty the inventory of a dead player, they have their own tests.</p>
 */
public class ClearInventoryConservationTest extends MenuRuntimeTestBase {

    private static final Material[] REAL = {Material.DIRT, Material.EMERALD, Material.DIAMOND, Material.STONE, Material.GOLD_INGOT};
    private static final Material[] TAKEN = {Material.DIRT, Material.EMERALD, Material.DIAMOND, Material.STONE};
    private static final int STEPS = 30;
    private static final Key HIDDEN_KEY = ZMenuKeys.key("cons_hidden");

    private final RecordingHiddenInventory hiddenInventory = new RecordingHiddenInventory(plugin);
    private HiddenInventoryBridge bridge;
    private final List<Menu> menus = new ArrayList<>();
    private final List<String> log = new ArrayList<>();
    private final Set<String> setAside = new HashSet<>();

    private Menu withButton(Menu menu, int slot) {
        for (Button button : ((ContainerMenu) menu).getButtons()) {
            button.setPlayerInventory(true);
        }
        return menu;
    }

    private void loadMenus() throws IOException {
        if (!this.manager.getRegistries().registry(Registries.CLEAR_INVENTORY_MODE).contains(HidingMode.KEY)) {
            this.manager.getRegistries().writable(Registries.CLEAR_INVENTORY_MODE).register("test", new HidingMode());
        }
        if (!this.manager.getRegistries().registry(Registries.CLEAR_INVENTORY_MODE).contains(HIDDEN_KEY)) {
            HiddenClearInventoryMode mode = new HiddenClearInventoryMode(HIDDEN_KEY, this.hiddenInventory);
            this.manager.getRegistries().writable(Registries.CLEAR_INVENTORY_MODE).register("test", mode);
            this.bridge = new HiddenInventoryBridge(this.hiddenInventory, mode);
        }
        String button = "items:\n  hand:\n    slot: %d\n" + item("GOLD_INGOT");
        this.menus.add(this.withButton(this.load("cons_default_button", "size: 9\nname: \"a\"\nclear-inventory: true\n" + button.formatted(0)), 0));
        this.menus.add(this.load("cons_default", "size: 9\nname: \"b\"\nclear-inventory: true\nitems: {}\n"));
        this.menus.add(this.withButton(this.load("cons_hiding_button", "size: 9\nname: \"c\"\nclear-inventory: true\nclear-inventory-type: zmenu:cons_hiding\n" + button.formatted(4)), 4));
        this.menus.add(this.withButton(this.load("cons_hidden_button", "size: 9\nname: \"f\"\nclear-inventory: true\nclear-inventory-type: zmenu:cons_hidden\n" + button.formatted(2)), 2));
        this.menus.add(this.withButton(this.load("cons_plain_button", "size: 9\nname: \"d\"\n" + button.formatted(1)), 1));
        this.menus.add(this.load("cons_plain", "size: 9\nname: \"e\"\nitems: {}\n"));
    }

    @Test
    public void noItemIsEverLostOrDuplicated() throws IOException {
        this.loadMenus();
        int seeds = Integer.getInteger("zmenu.conservation.seeds", 1000);
        this.manager.registerInventoryListener(this.bridge);
        try {
            for (int seed = 1; seed <= seeds; seed++) {
                this.run(seed);
            }
        } finally {
            this.manager.unregisterInventoryListener(this.bridge);
        }
        if (this.hiddenInventory.sentTo(2).stream().noneMatch("GOLD_INGOT"::equals)) fail("the hidden mode never showed its button");
        System.out.println("[conservation] " + seeds + " seeds, " + this.setAside.size() + " copies set aside as suspected duplicates (kept, not lost)");
    }

    private void run(int seed) {
        Random random = new Random(seed);
        this.log.clear();
        Map<Material, Integer> expected = new EnumMap<>(Material.class);

        PlayerMock player = this.player();
        player.getInventory().clear();
        for (int index = random.nextInt(8); index >= 0; index--) {
            int slot = random.nextInt(5) == 0 ? 40 : random.nextInt(36);
            ItemStack occupied = player.getInventory().getItem(slot);
            if (occupied != null && !occupied.isEmpty()) continue;
            Material material = REAL[random.nextInt(REAL.length)];
            int amount = 1 + random.nextInt(64);
            player.getInventory().setItem(slot, new ItemStack(material, amount));
            expected.merge(material, amount, Integer::sum);
            this.log.add("start " + material + " x" + amount + " in " + slot);
        }
        this.check(seed, player, expected, true);

        Menu current = null;
        for (int step = 0; step < STEPS; step++) {
            switch (random.nextInt(9)) {
                case 0, 1 -> {
                    current = this.menus.get(random.nextInt(this.menus.size()));
                    this.log.add("open " + current.key().value());
                    this.open(player, current);
                }
                case 2 -> {
                    if (current != null) {
                        this.log.add("open again " + current.key().value());
                        this.open(player, current);
                    }
                }
                case 3 -> {
                    this.log.add("leave");
                    this.leave(player);
                    current = null;
                }
                case 4 -> {
                    Material material = REAL[random.nextInt(REAL.length)];
                    int amount = 1 + random.nextInt(64);
                    int left = player.getInventory().addItem(new ItemStack(material, amount)).values().stream().mapToInt(ItemStack::getAmount).sum();
                    expected.merge(material, amount - left, Integer::sum);
                    this.log.add("give " + material + " x" + amount + " (" + left + " did not fit)");
                }
                case 5 -> {
                    Material material = TAKEN[random.nextInt(TAKEN.length)];
                    int amount = 1 + random.nextInt(32);
                    int notRemoved = player.getInventory().removeItem(new ItemStack(material, amount)).values().stream().mapToInt(ItemStack::getAmount).sum();
                    expected.merge(material, -(amount - notRemoved), Integer::sum);
                    this.log.add("take " + material + " x" + amount + " (" + notRemoved + " not there)");
                }
                case 6 -> {
                    if (player.getInventory().getItemInOffHand().isEmpty()) {
                        Material material = REAL[random.nextInt(REAL.length)];
                        player.getInventory().setItemInOffHand(new ItemStack(material, 1));
                        expected.merge(material, 1, Integer::sum);
                        this.log.add("off hand " + material);
                    }
                }
                case 7 -> {
                    this.log.add("quit and rejoin");
                    player.disconnect();
                    this.ticks(3L);
                    player.reconnect();
                    this.ticks(3L);
                    player.openInventory(server.createInventory(null, 9));
                    this.ticks(3L);
                    current = null;
                }
                default -> {
                    this.log.add("crash and rejoin");
                    PlayerMock rejoined = new PlayerMock(server, "Crash" + seed + "_" + step, UUID.randomUUID());
                    rejoined.getInventory().setContents(player.getInventory().getContents().clone());
                    player.getPersistentDataContainer().copyTo(rejoined.getPersistentDataContainer(), true);
                    player.disconnect();
                    server.addPlayer(rejoined);
                    this.ticks(3L);
                    rejoined.openInventory(server.createInventory(null, 9));
                    this.ticks(3L);
                    player = rejoined;
                    current = null;
                }
            }
            this.check(seed, player, expected, current == null);
        }

        this.log.add("leave");
        this.leave(player);
        this.check(seed, player, expected, true);
        player.disconnect();
    }

    private boolean isMarked(ItemStack itemStack) {
        return itemStack != null && !itemStack.isEmpty() && plugin.getDupeManager().isDupeItem(itemStack);
    }

    private void check(int seed, Player player, Map<Material, Integer> expected, boolean noMenu) {
        Map<Material, Integer> actual = new EnumMap<>(Material.class);
        List<ItemStack> held = new ArrayList<>();
        for (ItemStack itemStack : player.getInventory().getContents()) held.add(itemStack);
        held.add(player.getItemOnCursor());

        boolean menuShown = holder((PlayerMock) player) instanceof MenuView view && !view.isClosed();
        boolean hiddenShown = menuShown && ((MenuView) holder((PlayerMock) player)).getClearInventoryMode().key().equals(HIDDEN_KEY);
        for (ItemStack itemStack : held) {
            if (itemStack == null || itemStack.isEmpty()) continue;
            if (this.isMarked(itemStack)) {
                if (noMenu && !menuShown) this.failWith(seed, "a menu item is left outside a menu: " + itemStack);
                if (hiddenShown) this.failWith(seed, "a hidden inventory button was written in the real inventory: " + itemStack);
                continue;
            }
            actual.merge(itemStack.getType(), itemStack.getAmount(), Integer::sum);
        }

        PersistentDataContainer data = player.getPersistentDataContainer();
        List<byte[]> kept = new ArrayList<>(data.getOrDefault(new NamespacedKey(plugin, "pending_items"), PersistentDataType.LIST.byteArrays(), List.of()));
        PersistentDataContainer record = data.get(new NamespacedKey(plugin, "cleared_inventory"), PersistentDataType.TAG_CONTAINER);
        List<PersistentDataContainer> records = new ArrayList<>();
        if (record != null) records.add(record);
        for (NamespacedKey key : data.getKeys()) {
            if (!key.getKey().startsWith("suspected_duplicate_")) continue;
            records.add(data.get(key, PersistentDataType.TAG_CONTAINER));
            this.setAside.add(key.asString());
        }
        for (PersistentDataContainer container : records) {
            kept.addAll(container.getOrDefault(new NamespacedKey(plugin, "items"), PersistentDataType.LIST.byteArrays(), List.of()));
            kept.addAll(container.getOrDefault(new NamespacedKey(plugin, "stash"), PersistentDataType.LIST.byteArrays(), List.of()));
        }
        for (byte[] bytes : kept) {
            ItemStack itemStack = ItemStack.deserializeBytes(bytes);
            actual.merge(itemStack.getType(), itemStack.getAmount(), Integer::sum);
        }
        if (data.has(new NamespacedKey(plugin, "quarantined_items"))) this.failWith(seed, "items were quarantined");

        for (Material material : REAL) {
            int want = expected.getOrDefault(material, 0);
            int have = actual.getOrDefault(material, 0);
            if (want != have) this.failWith(seed, material + ": expected " + want + ", found " + have);
        }
    }

    private void failWith(int seed, String message) {
        fail("seed " + seed + ": " + message + "\nsteps:\n  " + String.join("\n  ", this.log));
    }

    /**
     * Leaves the real items in place, like {@code zmenu:packet_event}; it cannot cancel the buttons written in the
     * player inventory, so they are real writes, set aside and removed like in a menu without the packet mode.
     */
    private static final class HidingMode implements ClearInventoryMode {

        private static final Key KEY = ZMenuKeys.key("cons_hiding");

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
