package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.bedrock.inventory.BedrockInventory;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.event.MenuOpenEvent;
import fr.maxlego08.menu.api.item.click.ClickItemService;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.version.ClientVersionProvider;
import fr.maxlego08.menu.api.version.MinecraftVersion;
import fr.maxlego08.menu.dialog.ZDialogManager;
import fr.maxlego08.menu.hooks.bedrock.ZBedrockManager;
import fr.maxlego08.menu.hooks.bedrock.button.loader.BedrockButtonLoader;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.SimpleForm;
import fr.maxlego08.menu.hooks.bedrock.listener.BedrockReplacementListener;
import io.papermc.paper.dialog.Dialog;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.InstanceHolder;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@code open-with-item} of the dialogs and the Bedrock forms, the {@code open_item} action and the arguments of
 * {@code /zm giveopenitem}. MockBukkit cannot build a Paper dialog, and there is no Floodgate: both are stubs, the menus
 * are the loaded ones.
 */
public class OpenItemFormsTest extends ItemClickTestBase {

    private static final Set<UUID> BEDROCK_PLAYERS = new HashSet<>();
    private static final Set<UUID> OLD_CLIENTS = new HashSet<>();
    private static final List<UUID> FORMS_SENT = new ArrayList<>();
    private static boolean formsAreSent = true;
    private static Form lastForm;
    private static ZBedrockManager bedrock;
    private static Plugin addon;

    private final List<File> files = new ArrayList<>();
    private final List<Listener> listeners = new ArrayList<>();

    @BeforeAll
    public static void bedrock() throws ReflectiveOperationException {
        FloodgateApi floodgate = (FloodgateApi) Proxy.newProxyInstance(FloodgateApi.class.getClassLoader(), new Class<?>[]{FloodgateApi.class}, (proxy, method, arguments) -> switch (method.getName()) {
            case "isFloodgatePlayer" -> BEDROCK_PLAYERS.contains((UUID) arguments[0]);
            case "sendForm" -> {
                if (formsAreSent) FORMS_SENT.add((UUID) arguments[0]);
                lastForm = (Form) arguments[1];
                yield formsAreSent;
            }
            default -> null;
        });
        InstanceHolder.set(floodgate, null, null, null, null, null, UUID.randomUUID());
        bedrock = new ZBedrockManager(plugin);
        plugin.getInventoryManager().getRegistries().writable(Registries.BUTTON).register(plugin, new BedrockButtonLoader(plugin));
        Field field = ZMenuPlugin.class.getDeclaredField("bedrockManager");
        field.setAccessible(true);
        field.set(plugin, bedrock);
        assertSame(bedrock, plugin.getBedrockManager());
        addon = MockBukkit.createMockPlugin("zEssentials");
    }

    @BeforeEach
    public void clear() {
        BEDROCK_PLAYERS.clear();
        FORMS_SENT.clear();
        formsAreSent = true;
        console();
    }

    @AfterEach
    public void remove() {
        this.listeners.forEach(HandlerList::unregisterAll);
        this.files.forEach(File::delete);
        dialogs().deleteDialog(addon);
        dialogs().reloadDialogs();
        bedrock.reloadBedrockInventory();
    }

    private void listen(Listener listener) {
        this.listeners.add(listener);
        server.getPluginManager().registerEvents(listener, plugin);
    }

    private static ZDialogManager dialogs() {
        return (ZDialogManager) plugin.getDialogManager();
    }

    private static ClickItemService service() {
        return plugin.getClickItemService();
    }

    private static String openItem(String material, String name, String options) {
        return "open-with-item:\n  item:\n    material: " + material + "\n    name: \"" + name + "\"\n" + options.indent(2);
    }

    private static String message(String section, String text) {
        return section + ":\n  - type: message\n    messages: [\"" + text + "\"]\n";
    }

    private File file(Plugin owner, String folder, String name, String yaml) throws IOException {
        File file = new File(owner.getDataFolder(), folder + "/" + name + ".yml");
        file.getParentFile().mkdirs();
        Files.writeString(file.toPath(), yaml);
        this.files.add(file);
        return file;
    }

    /**
     * Loads a dialog, then puts in its place the same one with a stub built for the player.
     */
    private DialogInventory dialog(String name, String yaml, boolean builds) throws Exception {
        DialogInventory loaded = dialogs().loadInventory(plugin, this.file(plugin, "dialogs", name, "type: notice\nname: \"" + name + "\"\n" + yaml));
        Dialog stub = (Dialog) Proxy.newProxyInstance(Dialog.class.getClassLoader(), new Class<?>[]{Dialog.class}, (proxy, method, arguments) -> null);
        DialogInventory dialog = (DialogInventory) Proxy.newProxyInstance(DialogInventory.class.getClassLoader(), new Class<?>[]{DialogInventory.class}, (proxy, method, arguments) -> {
            if (method.getName().equals("buildDialog")) {
                if (!builds) throw new IllegalStateException("cannot be built");
                return stub;
            }
            if (method.getName().equals("equals")) return proxy == arguments[0];
            if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
            try {
                return method.invoke(loaded, arguments);
            } catch (InvocationTargetException exception) {
                throw exception.getCause();
            }
        });
        plugin.getInventoryManager().getRegistries().update(Registries.DIALOG, ZMenuKeys.NAMESPACE, editor -> {
            editor.remove(dialog.key());
            editor.register(dialog);
        });
        return dialog;
    }

    private DialogInventory dialog(String name, String yaml) throws Exception {
        return this.dialog(name, yaml, true);
    }

    private BedrockInventory<?, ?, ?> form(String name, String yaml) throws Exception {
        return bedrock.loadInventory(plugin, this.file(plugin, "bedrock", name, "type: simple\nname: \"" + name + "\"\n" + yaml));
    }

    private PlayerMock empty() {
        PlayerMock player = this.player();
        player.getInventory().clear();
        messages(player);
        return player;
    }

    private PlayerMock holding(Menu menu) {
        PlayerMock player = this.empty();
        ItemStack item = service().create(player, menu);
        assertNotNull(item);
        player.getInventory().setItemInMainHand(item);
        return player;
    }

    private PlayerMock bedrockHolding(Menu menu) {
        PlayerMock player = this.holding(menu);
        BEDROCK_PLAYERS.add(player.getUniqueId());
        return player;
    }

    private void use(PlayerMock player) {
        this.ticks(2L);
        click(player, Action.RIGHT_CLICK_AIR, player.getInventory().getItemInMainHand(), EquipmentSlot.HAND);
        this.ticks(3L);
    }

    private static OptionalInt left(PlayerMock player) {
        return service().usesLeft(player.getInventory().getItemInMainHand());
    }

    private static int count(PlayerMock player, Material material) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) count += item.getAmount();
        }
        for (Item item : player.getWorld().getEntitiesByClass(Item.class)) {
            if (item.getItemStack().getType() == material) count += item.getItemStack().getAmount();
        }
        return count;
    }

    private Menu opened(PlayerMock player) {
        return this.manager.session(player).currentMenu().orElse(null);
    }

    @Test
    public void anItemOpensADialogAndSpendsItsUses() throws Exception {
        DialogInventory dialog = this.dialog("of_dialog", openItem("PAPER", "Ticket %uses%", "uses: 2\ncooldown: 0\ndata:\n  from: \"%player%\"\n"
                + message("last-use-actions", "last use")) + message("open-actions", "opened"));
        PlayerMock player = this.holding(dialog);

        this.use(player);
        assertSame(dialog, this.opened(player));
        assertEquals(player.getName(), this.manager.session(player).data().value("from"));
        assertEquals(OptionalInt.of(1), left(player));
        assertEquals(List.of("opened"), messages(player));

        this.leave(player);
        dialogs().removeActiveDialog(player);
        this.use(player);
        assertTrue(player.getInventory().getItemInMainHand().isEmpty());
        assertEquals(List.of("opened", "last use"), messages(player));
    }

    @Test
    public void aDialogThatIsNotShownCostsNothing() throws Exception {
        String item = openItem("PAPER", "Ticket", "uses: 2\ncooldown: 60");
        PlayerMock failed = this.holding(this.dialog("of_failed", item, false));
        this.use(failed);
        assertEquals(OptionalInt.of(2), left(failed));

        DialogInventory denied = this.dialog("of_denied", openItem("PAPER", "Denied", "uses: 2\ncooldown: 60")
                + "open-requirement:\n  requirements:\n    - type: permission\n      permission: of.denied\n");
        PlayerMock refused = this.holding(denied);
        this.use(refused);
        assertEquals(OptionalInt.of(2), left(refused));
        assertNull(this.opened(refused));
        refused.addAttachment(plugin, "of.denied", true);
        this.use(refused);
        assertSame(denied, this.opened(refused), "a refused opening starts no cooldown");
        assertEquals(OptionalInt.of(1), left(refused));
        this.use(refused);
        assertEquals(OptionalInt.of(1), left(refused), "an opening does");
    }

    @Test
    public void aCancelledDialogCostsNothingAndTheMenuShownInsteadDoes() throws Exception {
        DialogInventory dialog = this.dialog("of_cancelled", openItem("PAPER", "Ticket", "uses: 3"));
        Menu other = this.load("of_other", "size: 9\nname: \"Other\"\nitems: {}\n");
        boolean[] replaces = {false};
        this.listen(new Listener() {
            @EventHandler
            public void onOpen(MenuOpenEvent event) {
                if (event.getMenu() != dialog) return;
                event.setCancelled(true);
                if (replaces[0]) manager.open(event.getRequest().withMenu(other));
            }
        });
        PlayerMock player = this.holding(dialog);
        this.use(player);
        assertEquals(OptionalInt.of(3), left(player));
        assertNull(holder(player));

        replaces[0] = true;
        this.use(player);
        assertSame(other, view(player).getMenuInventory());
        assertEquals(OptionalInt.of(2), left(player));
        assertNull(this.manager.getPendingUses().accept(player));
    }

    @Test
    public void aMenuTheRequirementOpensIsFree() throws Exception {
        this.load("of_refusal", "size: 9\nname: \"Refusal\"\nitems: {}\n");
        DialogInventory dialog = this.dialog("of_refusing", openItem("PAPER", "Ticket", "uses: 3")
                + "open-requirement:\n  requirements:\n    - type: permission\n      permission: of.refusing\n  deny:\n    - type: inventory\n      inventory: runtime_of_refusal\n");
        PlayerMock player = this.holding(dialog);
        this.use(player);
        assertEquals("runtime_of_refusal", view(player).getMenuInventory().getFileName());
        assertEquals(OptionalInt.of(3), left(player));
    }

    /**
     * Players whose client is too old for the dialogs, as ViaVersion tells.
     */
    private static final class OldClients implements ClientVersionProvider {

        @Override
        public @NotNull String getName() {
            return "old clients";
        }

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public @NotNull Optional<MinecraftVersion> getClientVersion(@NotNull Player player) {
            return OLD_CLIENTS.contains(player.getUniqueId()) ? Optional.of(MinecraftVersion.parse("1.21.4")) : Optional.empty();
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    public void aClientWithoutDialogsPaysTheFallbackInventory() throws Exception {
        Menu fallback = this.load("of_fallback", "size: 9\nname: \"Fallback\"\nitems: {}\n");
        DialogInventory dialog = this.dialog("of_old_client", openItem("PAPER", "Ticket", "uses: 2") + "fallback-inventory:\n  name: runtime_of_fallback\n");
        DialogInventory without = this.dialog("of_no_fallback", openItem("PAPER", "Other", "uses: 2"));
        Field field = plugin.getClientVersionManager().getClass().getDeclaredField("providers");
        field.setAccessible(true);
        ((List<ClientVersionProvider>) field.get(plugin.getClientVersionManager())).addFirst(new OldClients());

        PlayerMock player = this.holding(dialog);
        OLD_CLIENTS.add(player.getUniqueId());
        this.use(player);
        assertSame(fallback, view(player).getMenuInventory());
        assertEquals(OptionalInt.of(1), left(player));

        PlayerMock other = this.holding(without);
        OLD_CLIENTS.add(other.getUniqueId());
        this.use(other);
        assertNull(holder(other));
        assertEquals(OptionalInt.of(2), left(other));
    }

    @Test
    public void anItemOpensAFormForABedrockPlayerOnly() throws Exception {
        BedrockInventory<?, ?, ?> form = this.form("of_form", openItem("PAPER", "Form", "uses: 2\ndata:\n  from: item\n" + message("last-use-actions", "last use"))
                + message("open-actions", "opened"));
        PlayerMock java = this.holding(form);
        this.use(java);
        assertEquals(List.of(), FORMS_SENT);
        assertEquals(OptionalInt.of(2), left(java));
        assertEquals(1, messages(java).size(), "told the form is for Bedrock players");

        PlayerMock player = this.bedrockHolding(form);
        this.use(player);
        assertEquals(List.of(player.getUniqueId()), FORMS_SENT);
        assertSame(form, this.opened(player));
        assertEquals("item", this.manager.session(player).data().value("from"));
        assertEquals(OptionalInt.of(1), left(player));
        this.use(player);
        assertTrue(player.getInventory().getItemInMainHand().isEmpty());
        assertEquals(List.of("opened", "opened", "last use"), messages(player));
    }

    @Test
    public void aFormReadsTheDataOfItsItem() throws Exception {
        String button = "buttons:\n  ok:\n    type: bedrock_button\n    text: \"Button %open_from%\"\n    actions:\n      - type: message\n        messages: [\"clicked %open_from%\"]\n";
        BedrockInventory<?, ?, ?> form = this.form("of_data", "content: \"From %open_from%\"\n" + button + openItem("PAPER", "Form", "data:\n  from: \"%player%\"\n")
                + message("open-actions", "opened %open_from%") + message("close-actions", "closed %open_from%"));
        PlayerMock player = this.bedrockHolding(form);
        this.use(player);
        SimpleForm sent = (SimpleForm) lastForm;
        assertEquals("From " + player.getName(), sent.content());
        assertEquals("Button " + player.getName(), sent.buttons().getFirst().text());
        assertEquals(List.of("opened " + player.getName()), messages(player));
    }

    @Test
    public void aFormThatIsNotSentCostsNothing() throws Exception {
        BedrockInventory<?, ?, ?> form = this.form("of_unsent", openItem("PAPER", "Form", "uses: 2"));
        PlayerMock player = this.bedrockHolding(form);
        formsAreSent = false;
        this.use(player);
        assertEquals(OptionalInt.of(2), left(player));
        assertEquals(OpenResult.FAILED, bedrock.open(MenuOpenRequest.of(player, form)));
        formsAreSent = true;
        this.listen(new Listener() {
            @EventHandler
            public void onOpen(MenuOpenEvent event) {
                event.setCancelled(true);
            }
        });
        this.use(player);
        assertEquals(OpenResult.CANCELLED, bedrock.open(MenuOpenRequest.of(player, form)));
        assertEquals(OptionalInt.of(2), left(player));
        assertEquals(List.of(), FORMS_SENT);
    }

    @Test
    public void aFormOpensOnlyWithItsOwnService() throws Exception {
        Menu menu = this.load("of_not_a_form", "size: 9\nname: \"Chest\"\nitems: {}\n");
        assertEquals(OpenResult.FAILED, bedrock.open(MenuOpenRequest.of(this.empty(), menu)));
        assertTrue(console().contains("is not a Bedrock inventory"));
    }

    @Test
    public void theFormShownInsteadOfAMenuOrADialogIsPaid() throws Exception {
        BedrockInventory<?, ?, ?> form = this.form("of_replacement", "");
        String replacement = "inventory-replacement:\n  name: of_replacement\n  mode: CUMULUS\n";
        Menu menu = this.load("of_replaced", "size: 9\nname: \"Chest\"\nitems: {}\n" + replacement + openItem("PAPER", "Chest", "uses: 2\ndata:\n  from: menu\n"));
        DialogInventory dialog = this.dialog("of_replaced_dialog", replacement + openItem("PAPER", "Dialog", "uses: 2"));
        this.listen(new BedrockReplacementListener(bedrock, this.manager));

        PlayerMock player = this.bedrockHolding(menu);
        this.use(player);
        assertSame(form, this.opened(player));
        assertEquals("menu", this.manager.session(player).data().value("from"), "the form gets the data of the menu");
        assertEquals(OptionalInt.of(1), left(player));

        PlayerMock other = this.bedrockHolding(dialog);
        this.use(other);
        assertSame(form, this.opened(other));
        assertEquals(OptionalInt.of(1), left(other));
    }

    @Test
    public void menusOfTheSameNameKeepTheirOwnItem() throws Exception {
        Menu menu = this.load("of_same", "size: 9\nname: \"Chest\"\nitems: {}\n" + openItem("STONE", "Chest", "cooldown: 30\nshow-cooldown: true"));
        DialogInventory dialog = this.dialog("runtime_of_same", openItem("PAPER", "Dialog", "cooldown: 30\nshow-cooldown: true"));
        BedrockInventory<?, ?, ?> form = this.form("runtime_of_same", openItem("BOOK", "Form", ""));
        assertEquals(menu.key(), dialog.key());
        assertEquals(menu.key(), form.key());

        PlayerMock player = this.empty();
        NamespacedKey tag = new NamespacedKey("zmenu", "open-item");
        for (Map.Entry<Menu, String> expected : Map.of(menu, "zmenu:runtime_of_same", dialog, "dialog/zmenu:runtime_of_same", form, "bedrock/zmenu:runtime_of_same").entrySet()) {
            ItemStack item = service().create(player, expected.getKey());
            assertSame(expected.getKey(), service().find(item).orElseThrow());
            assertEquals(expected.getValue(), item.getPersistentDataContainer().get(tag, PersistentDataType.STRING));
        }
        assertEquals(NamespacedKey.fromString("zmenu:open-item/zmenu/runtime_of_same"), service().create(player, menu).getItemMeta().getUseCooldown().getCooldownGroup());
        assertEquals(NamespacedKey.fromString("zmenu:open-item/dialog/zmenu/runtime_of_same"), service().create(player, dialog).getItemMeta().getUseCooldown().getCooldownGroup());

        player.getInventory().setItemInMainHand(service().create(player, menu));
        this.use(player);
        assertSame(menu, view(player).getMenuInventory());
        this.leave(player);
        player.getInventory().setItemInMainHand(service().create(player, dialog));
        this.use(player);
        assertSame(dialog, this.opened(player), "the cooldown of the inventory is not the one of the dialog");
    }

    @Test
    public void theDialogsOfTwoPluginsKeepTheirOwnItem() throws Exception {
        DialogInventory own = this.dialog("of_homes", openItem("PAPER", "Own", ""));
        DialogInventory other = dialogs().loadInventory(addon, this.file(addon, "dialogs", "of_homes", "type: notice\nname: \"Homes\"\n" + openItem("BOOK", "Addon", "")));
        PlayerMock player = this.empty();

        assertEquals("zessentials:of_homes", other.key().asString());
        assertSame(own, service().find(service().create(player, own)).orElseThrow());
        ItemStack item = service().create(player, other);
        assertEquals(Material.BOOK, item.getType());
        assertSame(other, service().find(item).orElseThrow());

        dialogs().deleteDialog(addon);
        assertTrue(service().find(item).isEmpty(), "a removed dialog has no item any more");
    }

    @Test
    public void theInventoryWinsWhenADialogHasTheSameItem() throws Exception {
        DialogInventory dialog = this.dialog("a_same_look", openItem("CLOCK", "Same", ""));
        Menu menu = this.load("same_look", "size: 9\nname: \"Chest\"\nitems: {}\n" + openItem("CLOCK", "Same", ""));
        PlayerMock player = this.empty();
        player.getInventory().setItemInMainHand(dialog.openItem().item().build(player));
        this.use(player);
        assertSame(menu, view(player).getMenuInventory());
        String console = console();
        assertTrue(console.contains("The menus zmenu:runtime_same_look and dialog/zmenu:a_same_look have the same open-with-item"), console);
    }

    @Test
    public void aReloadedDialogUpdatesTheItemsOfThePlayers() throws Exception {
        PlayerMock player = this.empty();
        this.file(plugin, "dialogs", "of_reload", "type: notice\nname: \"Reload\"\n" + openItem("PAPER", "Before", ""));
        dialogs().reloadDialogs();
        player.getInventory().setItemInMainHand(service().create(player, dialogs().getDialog("of_reload").orElseThrow()));
        this.file(plugin, "dialogs", "of_reload", "type: notice\nname: \"Reload\"\n" + openItem("BOOK", "After", ""));
        dialogs().reloadDialogs();
        this.ticks(2L);
        assertEquals(Material.BOOK, player.getInventory().getItemInMainHand().getType());

        this.file(plugin, "bedrock", "of_reload_form", "type: simple\nname: \"Reload\"\n" + openItem("PAPER", "Before", ""));
        bedrock.reloadBedrockInventory();
        player.getInventory().setItemInMainHand(service().create(player, bedrock.getBedrockInventory("of_reload_form").orElseThrow()));
        this.file(plugin, "bedrock", "of_reload_form", "type: simple\nname: \"Reload\"\n" + openItem("CLOCK", "After", ""));
        bedrock.reloadBedrockInventory();
        this.ticks(2L);
        assertEquals(Material.CLOCK, player.getInventory().getItemInMainHand().getType());
    }

    private static void run(String command) {
        server.dispatchCommand(server.getConsoleSender(), command);
    }

    @Test
    public void theCommandGivesSeveralItemsWithSomeUses() throws Exception {
        this.load("of_command", "size: 9\nname: \"Chest\"\nitems: {}\n" + openItem("STONE", "Chest", "uses: 5"));
        this.load("of_unlimited", "size: 9\nname: \"Chest\"\nitems: {}\n" + openItem("CLOCK", "Unlimited", ""));
        this.dialog("of_command_dialog", openItem("PAPER", "Dialog", "uses: 5"));
        this.form("of_command_form", openItem("BOOK", "Form", ""));
        PlayerMock player = this.empty();

        run("zmenu giveopenitem runtime_of_command " + player.getName());
        this.ticks(1L);
        assertEquals(1, count(player, Material.STONE));
        assertEquals(OptionalInt.of(5), service().usesLeft(player.getInventory().getItem(0)));

        run("zmenu giveopenitem runtime_of_command " + player.getName() + " 100 2");
        this.ticks(1L);
        assertEquals(101, count(player, Material.STONE));
        assertEquals(OptionalInt.of(2), service().usesLeft(player.getInventory().getItem(1)));
        assertEquals(64, player.getInventory().getItem(1).getAmount());

        run("zmenu giveopenitem dialog/of_command_dialog " + player.getName() + " 3 99");
        run("zmenu giveopenitem of_command_form " + player.getName() + " 2");
        run("zmenu giveopenitem runtime_of_unlimited " + player.getName() + " 1 4");
        this.ticks(1L);
        assertEquals(3, count(player, Material.PAPER));
        assertEquals(OptionalInt.of(5), service().usesLeft(player.getInventory().getItem(player.getInventory().first(Material.PAPER))), "not more than the file");
        assertEquals(2, count(player, Material.BOOK));
        assertEquals(0, count(player, Material.CLOCK));
        assertTrue(console().contains("has no limited number of uses"));
    }

    @Test
    public void aNameFindsTheMenuThatHasAnItem() throws Exception {
        Menu menu = this.load("of_name", "size: 9\nname: \"Chest\"\nitems: {}\n");
        assertSame(menu, this.manager.getOpenItems().menus().find("runtime_of_name").orElseThrow());
        DialogInventory dialog = this.dialog("runtime_of_name", openItem("PAPER", "Dialog", ""));
        BedrockInventory<?, ?, ?> form = this.form("runtime_of_name", openItem("PAPER", "Form", ""));
        this.dialog("of_without_item", "");
        assertSame(dialog, this.manager.getOpenItems().menus().find("runtime_of_name").orElseThrow());
        assertSame(dialog, this.manager.getOpenItems().menus().find("Dialog/zMenu:runtime_of_name").orElseThrow());
        assertSame(form, this.manager.getOpenItems().menus().find("bedrock/runtime_of_name").orElseThrow());
        assertTrue(this.manager.getOpenItems().menus().find("dialog/of_nothing").isEmpty());
        assertEquals(Set.of("dialog/runtime_of_name", "bedrock/runtime_of_name"), Set.copyOf(this.manager.getOpenItems().menus().formNames()));
    }

    private void act(Player player, Placeholders placeholders, Map<String, Object> action) {
        List<fr.maxlego08.menu.api.action.Action> actions = plugin.getButtonManager().loadActions(List.of(action), "actions", new File("of_actions.yml"));
        fr.maxlego08.menu.api.action.Action.runAll(actions, this.manager.context(player, null, placeholders, MenuTrigger.CLICK));
        this.ticks(1L);
    }

    @Test
    public void theActionGivesTheItemOfAMenu() throws Exception {
        this.load("of_action", "size: 9\nname: \"Chest\"\nitems: {}\n" + openItem("STONE", "Chest", "uses: 5"));
        this.load("of_action_none", "size: 9\nname: \"Chest\"\nitems: {}\n");
        PlayerMock player = this.empty();
        console();

        this.act(player, new Placeholders(), Map.of("type", "open_item", "menu", "runtime_of_action"));
        assertEquals(1, count(player, Material.STONE));
        this.act(player, Placeholders.raw("name", "action").withRaw("many", "3").withRaw("left", "2"),
                Map.of("type", "open_item", "menu", "runtime_of_%name%", "amount", "%many%", "uses", "%left%"));
        assertEquals(4, count(player, Material.STONE));
        assertEquals(OptionalInt.of(2), service().usesLeft(player.getInventory().getItem(1)));
        assertEquals("", console());

        this.act(player, Placeholders.raw("many", "0"), Map.of("type", "open_item", "menu", "runtime_of_action", "amount", "%many%"));
        assertEquals(4, count(player, Material.STONE));
        this.act(player, new Placeholders(), Map.of("type", "open_item", "menu", "runtime_of_action_none"));
        assertTrue(console().contains("has no open-with-item"));
        this.act(player, new Placeholders(), Map.of("type", "open_item", "menu", "of_missing"));
        assertTrue(console().contains("no menu is named of_missing"));
        this.act(player, new Placeholders(), Map.of("type", "open_item"));
        assertTrue(console().contains("it needs the menu whose item is given"));
        this.act(player, new Placeholders(), Map.of("type", "open_item", "menu", "runtime_of_action", "uses", "-1"));
        assertTrue(console().contains("the uses -1 is not a number from 1"));
        assertEquals(4, count(player, Material.STONE));
    }

    @Test
    public void theActionIsWrittenAsItWasRead() {
        Map<String, Object> written = Map.of("type", "open_item", "menu", "dialog/shop", "amount", "%many%", "uses", 2);
        List<fr.maxlego08.menu.api.action.Action> actions = plugin.getButtonManager().loadActions(List.of(written), "actions", new File("of_actions.yml"));
        Map<String, Object> serialized = actions.getFirst().serialize();
        written.forEach((key, value) -> assertEquals(value, serialized.get(key), key));
    }

    @Test
    public void theServiceRefusesNegativeNumbers() throws Exception {
        Menu menu = this.load("of_negative", "size: 9\nname: \"Chest\"\nitems: {}\n" + openItem("STONE", "Chest", "uses: 5"));
        PlayerMock player = this.empty();
        assertThrows(IllegalArgumentException.class, () -> service().give(player, menu, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> service().give(player, menu, 0, -1));
        assertFalse(service().give(player, this.load("of_negative_none", "size: 9\nname: \"Chest\"\nitems: {}\n"), 2, 0));
        assertEquals(0, count(player, Material.STONE));
    }
}
