package fr.maxlego08.menu;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.RegistrationException;
import fr.maxlego08.menu.registry.ZRegistryManager;
import fr.maxlego08.menu.test.DataComponentTestBase;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DataComponentTest extends DataComponentTestBase {

    private static MenuPlugin menuPlugin;
    private ZRegistryManager registries;
    private ZComponentsManager componentsManager;

    @BeforeAll
    static void init() {
        MockBukkit.mock();
        menuPlugin = MockBukkit.load(ZMenuPlugin.class, true); // MockBukkit server
    }

    @AfterAll
    static void tearDown() {
        MockBukkit.unmock();
    }


    @BeforeEach
    void setup() {
        this.registries = new ZRegistryManager();
        this.componentsManager = new ZComponentsManager(this.registries);
    }

    @Test
    void testAllKnownComponents() {
        this.componentsManager.initializeDefaultComponents(menuPlugin);

        Set<String> registered = new HashSet<>(this.componentsManager.getRegisteredComponentNames());

        checkComponents(registered);
    }

    @Test
    void testRegistrationWithDuplicateNameIsRefused() {
        ItemComponentLoader first = new ItemComponentLoader("duplicate-test") {
            @Override
            public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
                return null;
            }
        };

        this.register(first);

        ItemComponentLoader second = new ItemComponentLoader("duplicate-test") {
            @Override
            public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
                return null;
            }
        };

        assertThrows(RegistrationException.class, () -> this.register(second));

        assertSame(first, this.componentsManager.getLoader("duplicate-test").orElseThrow());
        assertSame(first, this.componentsManager.getLoader("minecraft:duplicate_test").orElseThrow());
    }

    @Test
    void testRegistrationWithDistinctNamesSucceeds() {
        ItemComponentLoader first = new ItemComponentLoader("distinct-a") {
            @Override
            public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
                return null;
            }
        };

        ItemComponentLoader second = new ItemComponentLoader("distinct-b") {
            @Override
            public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
                return null;
            }
        };

        this.register(first);
        this.register(second);

        assertSame(first, this.componentsManager.getLoader("distinct-a").orElseThrow());
        assertSame(second, this.componentsManager.getLoader("distinct-b").orElseThrow());
    }

    private void register(ItemComponentLoader loader) {
        this.registries.writable(Registries.ITEM_COMPONENT).register("test", loader, loader.aliases());
    }
}
