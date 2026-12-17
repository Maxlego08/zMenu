package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuAttribute;
import fr.maxlego08.menu.api.menu.MenuOption;
import fr.maxlego08.menu.api.menu.MenuOptionTarget;
import fr.maxlego08.menu.api.menu.type.AnvilMenu;
import fr.maxlego08.menu.api.menu.type.ChestMenu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.type.MenuType;
import fr.maxlego08.menu.api.registry.Registries;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The immutable menu model: menu types, builders, options and attributes.
 */
public class MenuModelTest extends MenuRuntimeTestBase {

    private static final MenuAttribute<Integer> COOLDOWN = MenuAttribute.of(Key.key("runtime", "cooldown"), Integer.class);

    private static final class CooldownOption implements MenuOption {

        @Override
        public @NotNull Key key() {
            return Key.key("runtime", "cooldown");
        }

        @Override
        public void load(@NotNull LoadContext context, @NotNull MenuOptionTarget target) {
            if (context.configuration().contains("cooldown")) target.attribute(COOLDOWN, context.configuration().getInt("cooldown"));
        }

        @Override
        public void serialize(@NotNull Menu menu, @NotNull ConfigurationSection section) {
            menu.attribute(COOLDOWN).ifPresent(value -> section.set("cooldown", value));
        }
    }

    private static final class HopperShopType implements MenuType {

        @Override
        public @NotNull Key key() {
            return Key.key("runtime", "hopper_shop");
        }

        @Override
        public @NotNull InventoryType inventoryType() {
            return InventoryType.HOPPER;
        }

        @Override
        public void load(@NotNull LoadContext context, @NotNull ContainerMenu.Builder builder) {
            builder.attribute(COOLDOWN, 42);
        }
    }

    @Test
    public void aChestFileGivesAChestMenuAndAnAnvilFileAnAnvilMenu() throws IOException {
        Menu chest = this.load("model_chest", "size: 9\nname: \"Chest\"\nitems: {}\n");
        Menu anvil = this.load("model_anvil", "type: ANVIL\nname: \"Anvil\"\n"
                + "rename-requirements:\n  first:\n    requirements:\n      - type: permission\n        permission: runtime.rename\nitems: {}\n");
        Menu hopper = this.load("model_hopper", "type: HOPPER\nname: \"Hopper\"\nitems: {}\n");

        assertInstanceOf(ChestMenu.class, chest);
        assertEquals(ZMenuKeys.key("chest"), ((ContainerMenu) chest).menuType().key());
        AnvilMenu anvilMenu = assertInstanceOf(AnvilMenu.class, anvil);
        assertEquals(1, anvilMenu.getRenameRequirements().size(), "the anvil type reads its own key");
        ContainerMenu hopperMenu = assertInstanceOf(ContainerMenu.class, hopper);
        assertEquals(InventoryType.HOPPER, hopperMenu.getType());
        assertEquals(ZMenuKeys.key("hopper"), hopperMenu.menuType().key(), "an inventory type without a registered type gets a plain one");
    }

    @Test
    public void aMenuFileCanChooseARegisteredMenuType() throws IOException {
        MenuType type = new HopperShopType();
        plugin.getInventoryManager().getRegistries().writable(Registries.MENU_TYPE).register(plugin, type);
        try {
            ContainerMenu menu = (ContainerMenu) this.load("model_custom_type", "type: HOPPER\nmenu-type: \"runtime:hopper_shop\"\nname: \"Shop\"\nitems: {}\n");
            assertSame(type, menu.menuType());
            assertEquals(42, menu.attribute(COOLDOWN).orElseThrow());

            YamlConfiguration written = new YamlConfiguration();
            menu.serialize(written);
            assertEquals("runtime:hopper_shop", written.getString("menu-type"));
        } finally {
            plugin.getInventoryManager().getRegistries().writable(Registries.MENU_TYPE).unregister(type.key());
        }
    }

    @Test
    public void anOptionReadsItsKeysIntoAnAttributeAndWritesThemBack() throws IOException {
        MenuOption option = new CooldownOption();
        plugin.getInventoryManager().getRegistries().writable(Registries.MENU_OPTION).register(plugin, option);
        try {
            Menu menu = this.load("model_option", "size: 9\nname: \"Option\"\ncooldown: 5\nitems: {}\n");
            assertEquals(5, menu.attribute(COOLDOWN).orElseThrow());

            YamlConfiguration written = new YamlConfiguration();
            menu.serialize(written);
            assertEquals(5, written.getInt("cooldown"));

            Menu without = this.load("model_no_option", "size: 9\nname: \"Option\"\nitems: {}\n");
            assertTrue(without.attribute(COOLDOWN).isEmpty());
        } finally {
            plugin.getInventoryManager().getRegistries().writable(Registries.MENU_OPTION).unregister(option.key());
        }
    }

    @Test
    public void toBuilderGivesAChangedCopyAndLeavesTheMenuAlone() throws IOException {
        ContainerMenu menu = (ContainerMenu) this.load("model_copy", "size: 9\nname: \"Before\"\nupdate-interval: 500\nitems: {}\n");

        ContainerMenu copy = menu.toBuilder().name("After").size(18).build();

        assertNotSame(menu, copy);
        assertEquals("Before", menu.getName());
        assertEquals(9, menu.size());
        assertEquals("After", copy.getName());
        assertEquals(18, copy.size());
        assertEquals(500, copy.getUpdateInterval(), "what is not changed is copied");
        assertEquals(menu.key(), copy.key());
    }

    @Test
    public void aBuilderBuildsOnce() {
        MenuType chest = plugin.getInventoryManager().getRegistries().registry(Registries.MENU_TYPE).get(ZMenuKeys.key("chest")).orElseThrow();
        ContainerMenu.Builder builder = this.manager.newContainerMenu(chest, plugin, "model_once");
        builder.build();
        assertThrows(IllegalStateException.class, builder::build);
    }

    @Test
    public void aMenuBuiltFromCodeOpens() {
        MenuType chest = plugin.getInventoryManager().getRegistries().registry(Registries.MENU_TYPE).get(ZMenuKeys.key("chest")).orElseThrow();
        ContainerMenu menu = this.manager.newContainerMenu(chest, plugin, "model_code")
                .name("From code")
                .size(9)
                .fillItem(ContainerMenu.fill(plugin.getItemStackService().newItem().material("DIAMOND").build()))
                .build();
        PlayerMock player = this.player();

        this.open(player, menu);

        assertSame(menu, view(player).getMenuInventory());
        assertEquals(Material.DIAMOND, top(player).getItem(0).getType());
        assertEquals(ZMenuKeys.fileKey(plugin.getName(), "model_code"), menu.key());
    }

    @Test
    public void theMenusOfAFileAreImmutable() throws IOException {
        ContainerMenu menu = (ContainerMenu) this.load("model_immutable", "size: 9\nname: \"Immutable\"\nitems:\n  a:\n    slot: 0\n" + item("STONE"));
        assertThrows(UnsupportedOperationException.class, () -> menu.getButtons().clear());
        assertThrows(UnsupportedOperationException.class, () -> menu.getPatterns().clear());
        assertThrows(UnsupportedOperationException.class, () -> menu.getOpenActions().clear());
        assertThrows(UnsupportedOperationException.class, () -> menu.getTranslatedNames().clear());
        assertFalse(menu.getButtons().isEmpty());
    }

    @Test
    public void aDeluxeMenusFileKeepsItsInventoryType() throws IOException {
        ContainerMenu menu = (ContainerMenu) this.load("model_deluxe", "menu_title: \"Deluxe\"\ninventory_type: HOPPER\nitems: {}\n");
        assertEquals(InventoryType.HOPPER, menu.getType());
        assertEquals(List.of(), menu.getOpenActions());
    }
}
