package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.ZInventoryManager;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.common.utils.cache.YamlFileCache;
import fr.maxlego08.menu.api.menu.view.MenuView;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Boots zMenu once per test class and opens real menus on mock players. It is the safety net of the menu runtime
 * rewrite: the tests describe what players see (the open window, its items, their own inventory, messages) so they
 * keep their meaning when the engine classes are renamed or split.
 *
 * <p>MockBukkit gives a player no top inventory when nothing is open, so "leaving" the menus is done by opening a
 * plain chest without holder, which is what zMenu sees when a player opens another plugin's inventory.</p>
 */
public abstract class MenuRuntimeTestBase {

    protected static ServerMock server;
    protected static ZMenuPlugin plugin;

    protected ZInventoryManager manager;
    private final List<File> created = new ArrayList<>();

    @BeforeAll
    public static void boot() {
        server = MockBukkit.mock(new MenuServerMock());
        plugin = MockBukkit.load(ZMenuPlugin.class, true);
        Configuration.apply(plugin.getZMenuSettings().snapshot().with(ZMenuSettings.COOLDOWN_CLICK, false));
    }

    @AfterAll
    public static void shutdown() {
        MockBukkit.unmock();
    }

    @BeforeEach
    public void prepare() {
        this.manager = plugin.getInventoryManager();
    }

    @AfterEach
    public void deleteFiles() {
        for (int index = this.created.size() - 1; index >= 0; index--) {
            File file = this.created.get(index);
            this.manager.getInventories(plugin).stream()
                    .filter(menu -> file.equals(menu.getFile()))
                    .toList()
                    .forEach(this.manager::deleteInventory);
            file.delete();
        }
        this.created.clear();
        YamlFileCache.clearCache();
    }

    /**
     * Writes a menu file deleted after the test, without loading it.
     */
    protected File write(String name, String yaml) throws IOException {
        File file = new File(plugin.getDataFolder(), "inventories/runtime_" + name + ".yml");
        file.getParentFile().mkdirs();
        Files.writeString(file.toPath(), yaml);
        this.created.add(file);
        YamlFileCache.clearCache();
        return file;
    }

    protected Menu load(String name, String yaml) throws IOException {
        File file = this.write(name, yaml);
        Menu menu;
        try {
            menu = this.manager.loadInventory(plugin, file);
        } catch (InventoryException exception) {
            throw new IllegalStateException("menu " + name + " did not load", exception);
        }
        if (menu == null) throw new IllegalStateException("menu " + name + " did not load");
        return menu;
    }

    protected PlayerMock player() {
        PlayerMock player = server.addPlayer();
        player.openInventory(server.createInventory(null, 9));
        return player;
    }

    protected void ticks(long ticks) {
        server.getScheduler().performTicks(ticks);
    }

    protected void open(PlayerMock player, Menu menu) {
        this.open(player, menu, 1);
    }

    protected void open(PlayerMock player, Menu menu, int page) {
        this.manager.open(player, menu, page);
        this.ticks(2L);
    }

    protected void leave(PlayerMock player) {
        player.openInventory(server.createInventory(null, 9));
        this.ticks(3L);
    }

    protected void click(PlayerMock player, int slot) {
        this.click(player, slot, ClickType.LEFT);
    }

    protected void click(PlayerMock player, int slot, ClickType clickType) {
        player.simulateInventoryClick(player.getOpenInventory(), clickType, slot);
        this.ticks(3L);
    }

    protected static Inventory top(PlayerMock player) {
        return player.getOpenInventory().getTopInventory();
    }

    protected static InventoryHolder holder(PlayerMock player) {
        Inventory top = top(player);
        return top == null ? null : top.getHolder();
    }

    protected static MenuView view(PlayerMock player) {
        return assertInstanceOf(MenuView.class, holder(player), "a zMenu menu is open");
    }

    protected static List<String> messages(PlayerMock player) {
        List<String> messages = new ArrayList<>();
        for (String message = player.nextMessage(); message != null; message = player.nextMessage()) {
            messages.add(message);
        }
        return messages;
    }

    protected static String item(String material) {
        return "    item:\n      material: " + material + "\n";
    }
}
