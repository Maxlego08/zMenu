package fr.maxlego08.menu;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.dialog.DialogType;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.menu.pattern.PatternManager;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.rule.MaterialTag;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.api.text.TextTag;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderService;
import fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder;
import fr.maxlego08.menu.dialog.ZDialogManager;
import fr.maxlego08.menu.inventory.zinv.ZMenuType;
import fr.maxlego08.menu.registry.CoreRegistries;
import fr.maxlego08.menu.registry.TypeLoader;
import fr.maxlego08.menu.registry.ZRegistryManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Tag;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The registries P7 added: patterns, dialogs, the type loaders, and what addons register through
 * {@link fr.maxlego08.menu.api.registry.RegistrationContext}.
 */
public class FolderRegistriesTest {

    private static ZMenuPlugin plugin;
    private static ZRegistryManager registries;
    private static Plugin addon;

    private final List<File> created = new ArrayList<>();

    @BeforeAll
    public static void init() {
        MockBukkit.mock();
        plugin = MockBukkit.load(ZMenuPlugin.class, true);
        registries = plugin.getInventoryManager().getRegistries();
        addon = MockBukkit.createMockPlugin("RegistryAddon");
    }

    @AfterAll
    public static void tearDown() {
        MockBukkit.unmock();
    }

    @AfterEach
    public void cleanup() {
        for (int index = this.created.size() - 1; index >= 0; index--) {
            this.created.get(index).delete();
        }
        plugin.getPatternManager().loadPatterns();
    }

    private File write(String folder, String name, String content) throws IOException {
        File file = new File(plugin.getDataFolder(), folder + "/" + name + ".yml");
        for (File parent = file.getParentFile(); !parent.exists(); parent = parent.getParentFile()) {
            this.created.add(0, parent);
        }
        file.getParentFile().mkdirs();
        Files.writeString(file.toPath(), content);
        this.created.add(file);
        return file;
    }

    private static Pattern pattern(String name) {
        return new Pattern() {
            @Override
            public @NotNull String name() {
                return name;
            }

            @Override
            public int inventorySize() {
                return 9;
            }

            @Override
            public @NotNull Collection<Button> buttons() {
                return List.of();
            }

            @Override
            public boolean enableMultiPage() {
                return false;
            }
        };
    }

    @Test
    public void patternsOfTheFolderAreInTheRegistry() throws IOException {
        this.write("patterns", "registry_test_pattern", "name: registry_test_pattern\nsize: 9\nitems: {}\n");
        PatternManager patterns = plugin.getPatternManager();
        patterns.loadPatterns();

        assertTrue(registries.registry(Registries.PATTERN).contains(ZMenuKeys.key("registry_test_pattern")));
        assertTrue(patterns.getPattern("registry_test_pattern").isPresent());
    }

    @Test
    public void aPatternRegisteredFromCodeSurvivesAReload() {
        PatternManager patterns = plugin.getPatternManager();
        Pattern pattern = pattern("code_pattern");
        patterns.registerPattern(pattern);
        patterns.loadPatterns();
        assertTrue(patterns.getPattern("code_pattern").isPresent(), "kept by the provider");

        patterns.unregisterPattern(pattern);
        assertFalse(patterns.getPattern("code_pattern").isPresent());
        patterns.loadPatterns();
        assertFalse(patterns.getPattern("code_pattern").isPresent(), "not brought back by a reload");
    }

    @Test
    public void dialogsOfAFolderGetAPathKey() throws IOException {
        ZDialogManager dialogs = (ZDialogManager) plugin.getDialogManager();
        this.write("dialogs", "registry_info", "type: notice\nname: \"Root\"\n");
        this.write("dialogs", "registry_admin/registry_info", "type: notice\nname: \"Admin\"\n");
        dialogs.reloadDialogs();

        var registry = registries.registry(Registries.DIALOG);
        assertTrue(registry.contains(ZMenuKeys.key("registry_info")));
        assertTrue(registry.contains(ZMenuKeys.inventoryPathKey("registry_admin/registry_info")), registry.keys().toString());
        this.cleanup();
        this.created.clear();
        dialogs.reloadDialogs();
    }

    @Test
    public void aBrokenDialogKeepsItsPreviousVersion() throws IOException {
        ZDialogManager dialogs = (ZDialogManager) plugin.getDialogManager();
        File file = this.write("dialogs", "registry_kept", "type: notice\nname: \"Kept\"\n");
        dialogs.reloadDialogs();
        DialogInventory before = registries.registry(Registries.DIALOG).get(ZMenuKeys.key("registry_kept")).orElseThrow();

        Files.writeString(file.toPath(), "type: not_a_type\nname: \"Broken\"\n");
        dialogs.reloadDialogs();
        assertEquals(before, registries.registry(Registries.DIALOG).get(ZMenuKeys.key("registry_kept")).orElse(null));
        this.cleanup();
        this.created.clear();
        dialogs.reloadDialogs();
    }

    @Test
    public void typeLoadersAreRegistered() {
        assertTrue(registries.registry(Registries.MENU_TYPE).contains(ZMenuType.defaultKey(InventoryType.CHEST)));
        assertTrue(registries.registry(Registries.MENU_TYPE).contains(ZMenuType.defaultKey(InventoryType.ANVIL)));
        for (DialogType type : List.of(DialogType.NOTICE, DialogType.CONFIRMATION, DialogType.MULTI_ACTION, DialogType.SERVER_LINKS, DialogType.DIALOG_LIST)) {
            assertTrue(registries.registry(CoreRegistries.DIALOG_TYPE).contains(TypeLoader.key(type)), type.name());
        }
    }

    @Test
    public void anAddonRegistersAsItself() {
        plugin.registerAddon(addon, context -> {
            context.registry(Registries.MATERIAL_TAG).register(MaterialTag.of("addon_wool", Tag.WOOL));
            context.reloadable(Registries.PATTERN, reload -> reload.register(pattern("addon_pattern")));
        });

        assertEquals("RegistryAddon", registries.registry(Registries.MATERIAL_TAG).owner(ZMenuKeys.key("addon_wool")).orElse(null));
        assertTrue(plugin.getPatternManager().getPattern("addon_pattern").isPresent(), "the registry got the provider is reloaded at once");

        registries.unregisterOpen(addon.getName());
        assertFalse(registries.registry(Registries.MATERIAL_TAG).contains(ZMenuKeys.key("addon_wool")));
        assertFalse(plugin.getPatternManager().getPattern("addon_pattern").isPresent(), "its provider is removed with it");
    }

    @Test
    public void aTextTagWorksWhileItIsRegistered() {
        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
        plugin.registerAddon(addon, context -> context.registry(Registries.TEXT_TAG)
                .register(TextTag.of("registrytest", net.kyori.adventure.text.minimessage.tag.Tag.selfClosingInserting(Component.text("tagged")))));

        assertEquals("a tagged b", plain.serialize(TextService.get().flow().format("a <registrytest> b")));

        registries.unregisterOpen(addon.getName());
        assertFalse(plain.serialize(TextService.get().flow().format("a <registrytest> b")).contains("tagged"), "removed with its owner");
    }

    @Test
    public void placeholdersAreARegistry() {
        PlaceholderService service = plugin.getInventoryManager().getPlaceholderService();
        plugin.registerPlaceholder("registrytest_", (player, value) -> "zmenu-" + value);
        plugin.registerPlaceholder("registrytest_", (player, value) -> "second");
        assertTrue(registries.registry(Registries.PLACEHOLDER).contains(ZMenuKeys.parse("registrytest_")));
        assertEquals("zmenu-a", service.resolve("registrytest_a", null).asText(), "the first registration stays");

        plugin.registerAddon(addon, context -> context.registry(Registries.PLACEHOLDER)
                .register(ZMenuPlaceholder.prefix("addontest_").text(placeholder -> "addon-" + placeholder.argument())));
        assertEquals("addon-b", service.resolve("addontest_b", null).asText());

        registries.unregisterOpen(addon.getName());
        assertNull(service.resolve("addontest_b", null).asText());
        assertEquals("zmenu-a", service.resolve("registrytest_a", null).asText(), "zMenu's stay");
    }

    @Test
    public void zMenuCannotRegisterAsAnAddon() {
        assertThrows(IllegalArgumentException.class, () -> plugin.registerAddon(plugin, context -> {
        }));
    }
}
