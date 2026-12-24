package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.item.click.ClickItem;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder;
import fr.maxlego08.menu.common.utils.ZUtils;
import io.papermc.paper.event.player.PlayerItemFrameChangeEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Input;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareInventoryResultEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tag of the items that open a menu: who gets it, what it changes, and how these items are given.
 */
public class OpenItemTagTest extends ItemClickTestBase {

    private static final NamespacedKey TAG = new NamespacedKey("zmenu", "open-item");
    private static String value = "1";

    @BeforeAll
    public static void placeholder() {
        plugin.getInventoryManager().getRegistries().writable(Registries.PLACEHOLDER).register(plugin, ZMenuPlaceholder.exact("open_item_value").text(context -> value));
    }

    private Menu menu(String name, String item, String options) throws IOException {
        return this.menu(name, item, options, "");
    }

    private Menu menu(String name, String item, String options, String menuOptions) throws IOException {
        return this.load(name, "size: 9\nname: \"" + name + "\"\n" + menuOptions + "open-with-item:\n  item:\n" + item.indent(4)
                + "  actions: [RIGHT_CLICK_AIR, RIGHT_CLICK_BLOCK]\n" + options.indent(2) + "items: {}\n");
    }

    private Menu named(String name, String options) throws IOException {
        return this.menu(name, "material: PAPER\nname: \"" + name + "\"", options);
    }

    private static ItemStack look(Menu menu, Player player) {
        return ((ContainerMenu) menu).openItem().item().build(player);
    }

    private ItemStack given(Menu menu, Player player) {
        ItemStack itemStack = this.manager.getOpenItems().create(player, menu);
        assertNotNull(itemStack);
        assertEquals(menu.key().asString(), tag(itemStack));
        return itemStack;
    }

    private static String tag(ItemStack itemStack) {
        return itemStack.getPersistentDataContainer().get(TAG, PersistentDataType.STRING);
    }

    private static String name(ItemStack itemStack) {
        return PlainTextComponentSerializer.plainText().serialize(itemStack.getItemMeta().displayName());
    }

    private PlayerMock holding(ItemStack itemStack) {
        PlayerMock player = this.player();
        player.getInventory().clear();
        player.getInventory().setItemInMainHand(itemStack);
        return player;
    }

    private static ItemStack hand(PlayerMock player) {
        return player.getInventory().getItemInMainHand();
    }

    private void use(PlayerMock player) {
        rightClick(player, hand(player));
        this.ticks(3L);
    }

    private void assertOpens(Menu menu, PlayerMock player) {
        this.use(player);
        assertSame(menu, view(player).getMenuInventory());
        this.leave(player);
    }

    private void assertNothingOpens(PlayerMock player) {
        this.use(player);
        assertNull(holder(player));
    }

    private static PlayerInteractEvent clickBlock(PlayerMock player, Action action, Material type) {
        Block block = player.getWorld().getBlockAt(3, 5, 3);
        block.setType(type);
        PlayerInteractEvent event = new PlayerInteractEvent(player, action, hand(player), block, BlockFace.UP, EquipmentSlot.HAND);
        event.callEvent();
        return event;
    }

    @Test
    public void aGivenItemOpensWhateverItsTextBecomes() throws IOException {
        value = "1";
        Menu menu = this.menu("tag_given", "material: PAPER\nname: \"Level %zmenu_open_item_value%\"", "");
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(this.given(menu, player));
        value = "2";
        this.assertOpens(menu, player);
    }

    @Test
    public void anOldItemIsConvertedOnItsFirstClick() throws IOException {
        value = "1";
        Menu menu = this.menu("tag_convert", "material: PAPER\nname: \"Level %zmenu_open_item_value%\"", "");
        PlayerMock player = this.player();
        ItemStack old = look(menu, player);
        old.setAmount(16);
        player.getInventory().setItemInMainHand(old.clone());
        assertNull(tag(hand(player)));
        this.assertOpens(menu, player);

        assertEquals(menu.key().asString(), tag(hand(player)));
        assertEquals(16, hand(player).getAmount());
        value = "2";
        this.assertOpens(menu, player);
    }

    @Test
    public void theOffHandIsConvertedToo() throws IOException {
        Menu menu = this.named("tag_offhand", "");
        PlayerMock player = this.holding(new ItemStack(Material.DIRT));
        player.getInventory().setItemInOffHand(look(menu, player));
        click(player, Action.RIGHT_CLICK_AIR, player.getInventory().getItemInOffHand(), EquipmentSlot.OFF_HAND);
        assertEquals(menu.key().asString(), tag(player.getInventory().getItemInOffHand()));
        assertNull(tag(hand(player)));
    }

    @Test
    public void anOrdinaryItemIsNeverConverted() throws IOException {
        Menu bare = this.menu("tag_bare", "material: COMPASS", "");
        PlayerMock player = this.holding(new ItemStack(Material.COMPASS));
        this.assertOpens(bare, player);
        assertNull(tag(hand(player)), "every compass looks like this one");

        Menu material = this.menu("tag_material", "material: DIAMOND_SWORD\nname: \"Menu\"", "type: material");
        ItemStack sword = new ItemStack(Material.DIAMOND_SWORD);
        sword.addEnchantment(Enchantment.SHARPNESS, 3);
        player.getInventory().setItemInMainHand(sword.clone());
        this.assertOpens(material, player);
        this.manager.getOpenItems().update(player);
        assertEquals(sword, hand(player));
    }

    @Test
    public void convertFalseLeavesTheItemAsItIs() throws IOException {
        Menu menu = this.named("tag_noconvert", "convert: false");
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(look(menu, player));
        this.assertOpens(menu, player);
        assertNull(tag(hand(player)));
        this.assertOpens(menu, player);
    }

    @Test
    public void aDeniedClickConvertsNothing() throws IOException {
        Menu menu = this.named("tag_denied", "");
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(look(menu, player));
        PlayerInteractEvent event = event(player, Action.RIGHT_CLICK_BLOCK, hand(player), EquipmentSlot.HAND);
        event.setCancelled(true);
        event.callEvent();
        assertNull(tag(hand(player)));
    }

    @Test
    public void anEmptiedInventoryComesBackWithTheTag() throws IOException {
        Menu menu = this.menu("tag_clear", "material: PAPER\nname: \"Clear\"", "", "clear-inventory: true\n");
        PlayerMock player = this.holding(new ItemStack(Material.DIRT));
        ItemStack old = look(menu, player);
        old.setAmount(5);
        player.getInventory().setItemInMainHand(old);
        this.use(player);
        assertTrue(hand(player).isEmpty(), "stored away");
        this.leave(player);
        assertEquals(menu.key().asString(), tag(hand(player)));
        assertEquals(5, hand(player).getAmount());
    }

    @Test
    public void anEditedFileUpdatesTheItemsOfThePlayers() throws IOException {
        Menu menu = this.menu("tag_edit", "material: PAPER\nname: \"Before\"", "");
        PlayerMock player = this.player();
        player.getInventory().clear();
        ItemStack old = this.given(menu, player);
        old.setAmount(7);
        player.getInventory().setItem(20, old);
        ItemStack stone = new ItemStack(Material.STONE, 3);
        player.getInventory().setItem(21, stone);

        this.write("tag_edit", "size: 9\nname: \"Edited\"\nopen-with-item:\n  item:\n    material: BOOK\n    name: \"After\"\n  actions: [RIGHT_CLICK_AIR]\nitems: {}\n");
        this.manager.reloadInventory(menu);
        this.ticks(2L);

        ItemStack updated = player.getInventory().getItem(20);
        assertEquals(Material.BOOK, updated.getType());
        assertEquals("After", name(updated));
        assertEquals(7, updated.getAmount());
        assertEquals(menu.key().asString(), tag(updated));
        assertEquals(stone, player.getInventory().getItem(21));
    }

    @Test
    public void theShownTextIsRefreshedOnJoin() throws IOException {
        value = "1";
        Menu menu = this.menu("tag_join", "material: PAPER\nname: \"Level %zmenu_open_item_value%\"", "");
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(this.given(menu, player));
        value = "9";
        player.disconnect();
        player.reconnect();
        assertEquals("Level 9", this.shownName(player, hand(player)));
        assertEquals("Level 1", name(hand(player)), "the real item never changes");
    }

    @Test
    public void anItemHoldingOthersOrUsableIsNotRebuilt() throws IOException {
        Menu bundle = this.menu("tag_bundle", "material: BUNDLE\nname: \"Bundle\"", "");
        PlayerMock player = this.player();
        ItemStack filled = this.given(bundle, player);
        filled.editMeta(BundleMeta.class, meta -> meta.addItem(new ItemStack(Material.DIAMOND, 5)));
        player.getInventory().setItemInMainHand(filled.clone());
        this.manager.getOpenItems().update(player);
        assertTrue(((BundleMeta) hand(player).getItemMeta()).hasItems(), "the diamonds are still in it");

        Menu usable = this.menu("tag_usable_sword", "material: DIAMOND_SWORD\nname: \"Sword\"", "usable: true");
        ItemStack sword = this.given(usable, player);
        sword.addEnchantment(Enchantment.SHARPNESS, 3);
        player.getInventory().setItemInMainHand(sword.clone());
        this.manager.getOpenItems().update(player);
        assertEquals(3, hand(player).getEnchantmentLevel(Enchantment.SHARPNESS));
    }

    @Test
    public void aTagOfAMissingMenuIsReplaced() throws IOException {
        Menu menu = this.named("tag_renamed", "");
        PlayerMock player = this.player();
        ItemStack old = look(menu, player);
        old.editPersistentDataContainer(container -> container.set(TAG, PersistentDataType.STRING, "zmenu:gone"));
        player.getInventory().setItemInMainHand(old);
        this.manager.getOpenItems().update(player);
        assertEquals("zmenu:gone", tag(hand(player)));
        this.assertOpens(menu, player);
        assertEquals(menu.key().asString(), tag(hand(player)));
    }

    @Test
    public void aStrangeTagIsIgnored() throws IOException {
        this.named("tag_strange", "");
        ItemStack strange = new ItemStack(Material.PAPER);
        strange.editPersistentDataContainer(container -> container.set(TAG, PersistentDataType.INTEGER, 4));
        PlayerMock player = this.holding(strange);
        this.manager.getOpenItems().update(player);
        this.assertNothingOpens(player);
        assertFalse(isItemDenied(clickBlock(player, Action.RIGHT_CLICK_BLOCK, Material.STONE)));
    }

    @Test
    public void twoMenusMayShareAnItemWithOtherClicks() throws IOException {
        String item = "size: 9\nname: \"Shared\"\nopen-with-item:\n  item:\n    material: PAPER\n    name: \"Two clicks\"\n  actions: [%s]\nitems: {}\n";
        Menu right = this.load("tag_right", item.formatted("RIGHT_CLICK_AIR"));
        Menu left = this.load("tag_left", item.formatted("LEFT_CLICK_AIR"));
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(look(right, player));
        this.assertOpens(right, player);
        click(player, Action.LEFT_CLICK_AIR, hand(player), EquipmentSlot.HAND);
        this.ticks(3L);
        assertSame(left, view(player).getMenuInventory());
        assertEquals(right.key().asString(), tag(hand(player)), "it keeps its first tag");
    }

    @Test
    public void theTypeTagOnlyAcceptsGivenItems() throws IOException {
        Menu menu = this.named("tag_only", "type: tag");
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(look(menu, player));
        this.assertNothingOpens(player);
        player.getInventory().setItemInMainHand(this.given(menu, player));
        this.assertOpens(menu, player);
    }

    @Test
    public void theTypeRuleReadsItsRule() throws IOException {
        Menu menu = this.named("tag_rule", "type: rule\nrule:\n  type: material\n  materials: [CLOCK]\n  material: CLOCK");
        PlayerMock player = this.holding(new ItemStack(Material.COMPASS));
        this.assertNothingOpens(player);
        player.getInventory().setItemInMainHand(new ItemStack(Material.CLOCK));
        this.assertOpens(menu, player);
        assertNull(tag(hand(player)));

        console();
        this.named("tag_rule_missing", "type: rule");
        String console = console();
        assertTrue(console.contains("missing or invalid"), console);
    }

    @Test
    public void theOptionsAreWritten() throws IOException {
        Menu menu = this.named("tag_write", "type: rule\nconvert: false\nusable: true\nrule:\n  type: material\n  materials: [CLOCK]\n  material: CLOCK");
        YamlConfiguration written = new YamlConfiguration();
        ((ContainerMenu) menu).serialize(written);
        Menu read = this.load("tag_write_again", written.saveToString());
        ClickItem openItem = ((ContainerMenu) read).openItem();
        assertFalse(openItem.convert());
        assertTrue(openItem.usable());
        ItemStackSimilar similar = openItem.comparison();
        ItemStack clock = new ItemStack(Material.CLOCK);
        assertEquals("rule", similar.getName());
        assertTrue(similar.isSimilar(clock, clock));
        assertFalse(similar.isSimilar(clock, new ItemStack(Material.DIRT)));
    }

    @Test
    public void aTaggedItemIsNotUsedOnABlock() throws IOException {
        Menu menu = this.load("tag_place", "size: 9\nname: \"Torch\"\nopen-with-item:\n  item:\n    material: TORCH\n    name: \"Torch\"\n  actions: [LEFT_CLICK_AIR]\nitems: {}\n");
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(this.given(menu, player));
        PlayerInteractEvent chest = clickBlock(player, Action.RIGHT_CLICK_BLOCK, Material.CHEST);
        assertTrue(isItemDenied(chest));
        assertFalse(chest.useInteractedBlock() == Event.Result.DENY, "the chest opens");
        for (Material taking : new Material[]{Material.COMPOSTER, Material.JUKEBOX, Material.DECORATED_POT}) {
            assertSame(Event.Result.DENY, clickBlock(player, Action.RIGHT_CLICK_BLOCK, taking).useInteractedBlock(), taking.name());
        }
        assertFalse(isItemDenied(clickBlock(player, Action.LEFT_CLICK_BLOCK, Material.STONE)), "a block can be broken");
    }

    @Test
    public void anyFirstClickConvertsAndProtects() throws IOException {
        String yaml = "size: 9\nname: \"Torch\"\nopen-with-item:\n  item:\n    material: TORCH\n    name: \"First\"\n  actions: [LEFT_CLICK_AIR]\n%sitems: {}\n";
        Menu menu = this.load("tag_first", yaml.formatted(""));
        for (Action action : new Action[]{Action.RIGHT_CLICK_BLOCK, Action.LEFT_CLICK_BLOCK}) {
            PlayerMock player = this.player();
            ItemStack old = look(menu, player);
            old.setAmount(16);
            player.getInventory().setItemInMainHand(old);
            assertEquals(action.isRightClick(), isItemDenied(clickBlock(player, action, Material.STONE)), action.name());
            assertEquals(menu.key().asString(), tag(hand(player)), action.name());
            assertEquals(16, hand(player).getAmount());
            this.ticks(3L);
            assertNull(holder(player), "this click does not open the menu");
        }

        PlayerMock player = this.holding(new ItemStack(Material.TORCH));
        assertFalse(isItemDenied(clickBlock(player, Action.RIGHT_CLICK_BLOCK, Material.STONE)), "an ordinary torch is placed");
        assertNull(tag(hand(player)));

        menu = this.load("tag_first", yaml.formatted("  convert: false\n"));
        player.getInventory().setItemInMainHand(look(menu, player));
        assertFalse(isItemDenied(clickBlock(player, Action.RIGHT_CLICK_BLOCK, Material.STONE)));
        assertNull(tag(hand(player)));
    }

    private static void input(PlayerMock player, boolean walking) {
        new PlayerInputEvent(player, new Input() {
            @Override
            public boolean isForward() {
                return walking;
            }

            @Override
            public boolean isBackward() {
                return false;
            }

            @Override
            public boolean isLeft() {
                return false;
            }

            @Override
            public boolean isRight() {
                return false;
            }

            @Override
            public boolean isJump() {
                return false;
            }

            @Override
            public boolean isSneak() {
                return true;
            }

            @Override
            public boolean isSprint() {
                return false;
            }
        }).callEvent();
    }

    private String shownName(PlayerMock player, ItemStack item) {
        ItemStack shown = this.plugin.getInventoryManager().getLiveItemText().shown(player.getUniqueId(), item);
        return name(shown == null ? item : shown);
    }

    @Test
    public void onlyTheShownTextFollowsItsPlaceholders() throws IOException {
        value = "1";
        Menu menu = this.menu("tag_live", "material: PAPER\nname: \"Level %zmenu_open_item_value%\"\nlore: [\"Now %zmenu_open_item_value%\"]", "");
        PlayerMock player = this.holding(new ItemStack(Material.DIRT));
        ItemStack live = this.given(menu, player);
        live.setAmount(5);
        live.addUnsafeEnchantment(Enchantment.UNBREAKING, 2);
        player.getInventory().setItem(10, live);
        ItemStack untagged = look(menu, player);
        input(player, false);
        assertEquals("Level 1", this.shownName(player, live));

        this.ticks(11L);
        value = "2";
        this.ticks(60L);
        assertEquals("Level 1", this.shownName(player, live), "nothing is read on a timer");
        input(player, true);
        assertEquals("Level 1", this.shownName(player, live), "nothing is read while the player walks");
        input(player, false);
        ItemStack shown = this.plugin.getInventoryManager().getLiveItemText().shown(player.getUniqueId(), live);
        assertEquals("Level 2", name(shown));
        assertEquals("Now 2", PlainTextComponentSerializer.plainText().serialize(shown.getItemMeta().lore().getFirst()));
        assertEquals(5, shown.getAmount());
        assertEquals(2, shown.getEnchantmentLevel(Enchantment.UNBREAKING), "only the text changes");
        assertEquals(live, player.getInventory().getItem(10), "the real item never changes");
        assertEquals("Level 1", this.shownName(player, untagged), "not tagged, so not ours");

        value = "3";
        this.ticks(11L);
        assertEquals("Level 3", this.shownName(player, live), "read once more when the player stands still");

        value = "4";
        assertTrue(this.given(menu, player).isSimilar(this.stored(live)), "a new one goes in the same stack");

        player.getInventory().setItem(10, null);
        input(player, false);
        assertFalse(this.plugin.getInventoryManager().getLiveItemText().isShownTo(player.getUniqueId()));
    }

    private ItemStack stored(ItemStack item) {
        ItemStack copy = item.clone();
        copy.removeEnchantments();
        return copy;
    }

    /**
     * The names and the lore written as components are read again too. The mock server does not show a component in the
     * meta of its item, so only the reading is checked here.
     */
    @ParameterizedTest
    @ValueSource(strings = {"item-name: \"%s\"", "custom-name: \"%s\"", "lore: [\"%s\"]"})
    public void theTextOfAComponentIsLive(String component) throws Exception {
        value = "1";
        String name = "tag_live_" + component.substring(0, 4).replace('-', '_');
        PlayerMock player = this.holding(new ItemStack(Material.DIRT));
        Menu fixed = this.menu(name + "_fixed", "material: PAPER\ncomponents:\n  " + component.formatted("Level"), "");
        player.getInventory().setItem(10, this.given(fixed, player));
        input(player, false);
        assertFalse(this.plugin.getInventoryManager().getLiveItemText().isShownTo(player.getUniqueId()));

        Menu live = this.menu(name, "material: PAPER\ncomponents:\n  " + component.formatted("Level %zmenu_open_item_value%"), "");
        player.getInventory().setItem(11, this.given(live, player));
        input(player, false);
        assertTrue(this.plugin.getInventoryManager().getLiveItemText().isShownTo(player.getUniqueId()));
    }

    @Test
    public void aChestIsReadWhenItOpens() throws IOException {
        value = "1";
        Menu menu = this.menu("tag_live_chest", "material: PAPER\nname: \"Level %zmenu_open_item_value%\"", "");
        PlayerMock player = this.holding(new ItemStack(Material.DIRT));
        Inventory chest = Bukkit.createInventory(null, 27);
        ItemStack live = this.given(menu, player);
        chest.setItem(3, live);
        value = "2";
        player.openInventory(chest);
        assertEquals("Level 2", this.shownName(player, live));
        assertEquals("Level 1", name(chest.getItem(3)));
    }

    @Test
    public void theTextOfTheGiftIsKept() throws IOException {
        value = "1";
        Menu menu = this.menu("tag_gift", "material: PAPER\nname: \"Level %zmenu_open_item_value%\"", "live-text: false");
        PlayerMock player = this.holding(new ItemStack(Material.DIRT));
        player.getInventory().setItemInMainHand(this.given(menu, player));
        value = "2";
        input(player, false);
        assertFalse(this.plugin.getInventoryManager().getLiveItemText().isShownTo(player.getUniqueId()), "nothing is read again");
        player.disconnect();
        player.reconnect();
        this.manager.getOpenItems().update(player);
        assertEquals("Level 1", name(hand(player)), "a join or a reload keeps the text");
        assertEquals("Level 2", name(this.given(menu, player)), "a new one gets the text of now");

        YamlConfiguration written = new YamlConfiguration();
        ((ContainerMenu) menu).serialize(written);
        assertFalse(written.getBoolean("open-with-item.live-text", true));
        this.use(player);
        this.assertOpens(menu, player);
    }

    @Test
    public void aFixedTextCostsNothing() throws IOException {
        Menu menu = this.menu("tag_fixed", "material: PAPER\nname: \"Fixed\"", "");
        PlayerMock player = this.holding(this.given(menu, this.player()));
        input(player, false);
        assertFalse(this.plugin.getInventoryManager().getLiveItemText().isShownTo(player.getUniqueId()));
    }

    @Test
    public void usableAllowsEverything() throws IOException {
        Menu menu = this.load("tag_usable", "size: 9\nname: \"Usable\"\nopen-with-item:\n  item:\n    material: TORCH\n    name: \"Usable\"\n  actions: [LEFT_CLICK_AIR]\n  usable: true\nitems: {}\n");
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(this.given(menu, player));
        assertFalse(isItemDenied(clickBlock(player, Action.RIGHT_CLICK_BLOCK, Material.STONE)));
        assertFalse(clickBlock(player, Action.RIGHT_CLICK_BLOCK, Material.COMPOSTER).useInteractedBlock() == Event.Result.DENY);
    }

    @Test
    public void aTaggedItemIsNotGivenToAnEntity() throws IOException {
        Menu menu = this.menu("tag_entity", "material: WHEAT\nname: \"Wheat\"", "");
        PlayerMock player = this.player();
        player.getInventory().setItemInMainHand(this.given(menu, player));
        assertTrue(this.clickEntity(player, EntityType.ALLAY));
        assertFalse(this.clickEntity(player, EntityType.VILLAGER), "a villager still trades");
        player.getInventory().setItemInMainHand(this.given(this.named("tag_name", ""), player));
        assertFalse(this.clickEntity(player, EntityType.ZOMBIE));
        Menu nameTag = this.menu("tag_nametag", "material: NAME_TAG\nname: \"Menu\"", "");
        player.getInventory().setItemInMainHand(this.given(nameTag, player));
        assertTrue(this.clickEntity(player, EntityType.ZOMBIE));

        PlayerItemFrameChangeEvent frame = new PlayerItemFrameChangeEvent(player, null, hand(player), PlayerItemFrameChangeEvent.ItemFrameChangeAction.PLACE);
        frame.callEvent();
        assertTrue(frame.isCancelled());
    }

    private boolean clickEntity(PlayerMock player, EntityType type) {
        Entity entity = player.getWorld().spawnEntity(player.getLocation(), type);
        PlayerInteractEntityEvent event = new PlayerInteractEntityEvent(player, entity, EquipmentSlot.HAND);
        event.callEvent();
        entity.remove();
        return event.isCancelled();
    }

    @Test
    public void aTaggedItemIsNotCrafted() throws IOException {
        Menu menu = this.named("tag_craft", "");
        Menu usable = this.named("tag_craft_usable", "usable: true");
        PlayerMock player = this.player();
        assertTrue(this.crafts(player, new ItemStack(Material.PAPER)));
        assertTrue(this.crafts(player, look(menu, player)));
        assertFalse(this.crafts(player, this.given(menu, player)));
        assertTrue(this.crafts(player, this.given(usable, player)));
    }

    /**
     * @return whether both a crafting table and an anvil give a result with the item
     */
    private boolean crafts(PlayerMock player, ItemStack itemStack) {
        ItemStack result = new ItemStack(Material.MAP);
        CraftingInventory table = (CraftingInventory) server.createInventory(null, InventoryType.WORKBENCH);
        table.setMatrix(new ItemStack[]{null, itemStack, null, null, null, null, null, null, null});
        table.setResult(result);
        InventoryView view = player.openInventory(table);
        new PrepareItemCraftEvent(table, view, false).callEvent();
        boolean crafted = table.getResult() != null && !table.getResult().isEmpty();

        Inventory anvil = server.createInventory(null, InventoryType.ANVIL);
        anvil.setItem(0, itemStack);
        PrepareInventoryResultEvent event = new PrepareInventoryResultEvent(player.openInventory(anvil), result);
        event.callEvent();
        assertEquals(crafted, event.getResult() != null);
        return crafted;
    }

    private static void fill(PlayerMock player) {
        for (int slot = 0; slot < player.getInventory().getSize(); slot++) player.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
    }

    private static int dropped(PlayerMock player, Material material) {
        return player.getWorld().getEntitiesByClass(Item.class).stream().map(Item::getItemStack).filter(item -> item.getType() == material).mapToInt(ItemStack::getAmount).sum();
    }

    @Test
    public void whatDoesNotFitIsDropped() throws IOException {
        PlayerMock player = this.player();
        fill(player);
        player.getInventory().setItem(4, new ItemStack(Material.EMERALD, 60));
        ZUtils.give(player, new ItemStack(Material.EMERALD, 10));
        assertEquals(64, player.getInventory().getItem(4).getAmount());
        assertEquals(6, dropped(player, Material.EMERALD));
        player.getInventory().setItem(4, null);
        ZUtils.give(player, new ItemStack(Material.EMERALD, 10));
        assertEquals(10, player.getInventory().getItem(4).getAmount());
        assertEquals(6, dropped(player, Material.EMERALD));
    }

    @Test
    public void aCustomItemIsNotLostWithAFullInventory(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("full_item.yml");
        Files.writeString(file, "full_item:\n  material: HEART_OF_THE_SEA\n");
        plugin.getItemManager().loadCustomItem(file.toFile());
        PlayerMock player = this.player();
        fill(player);
        plugin.getItemManager().giveItem(player, "full_item");
        assertEquals(1, dropped(player, Material.HEART_OF_THE_SEA));
    }
}
