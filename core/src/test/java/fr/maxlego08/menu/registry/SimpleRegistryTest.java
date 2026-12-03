package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.animation.slot.SlotAnimation;
import fr.maxlego08.menu.api.animation.slot.SlotAnimationLoader;
import fr.maxlego08.menu.api.animation.slot.order.SequentialSlotAnimation;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.RegistrationException;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.RegistryListener;
import fr.maxlego08.menu.api.registry.RegistryType;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SimpleRegistryTest {

    private static SlotAnimationLoader factory(String name) {
        return new SlotAnimationLoader(ZMenuKeys.key(name)) {
            @Override
            public @NotNull SlotAnimation create(@NotNull Map<String, Object> options) {
                return new SequentialSlotAnimation();
            }
        };
    }

    private static SimpleRegistry<SlotAnimationLoader> newRegistry() {
        return new SimpleRegistry<>(Registries.SLOT_ANIMATION);
    }

    @Test
    void parseDefaultsToZMenuNamespace() {
        assertEquals(Key.key("zmenu", "from_center"), ZMenuKeys.parse(" From-Center "));
        assertEquals(Key.key("myplugin", "spin"), ZMenuKeys.parse("MyPlugin:spin"));
    }

    @Test
    void fileKeyKeepsDashesAndReplacesWhatAKeyCannotHold() {
        assertEquals(Key.key("zmenu", "my_shop"), ZMenuKeys.fileKey("zMenu", "My Shop"));
        assertEquals(Key.key("zmenu", "my-shop"), ZMenuKeys.fileKey("zMenu", "my-shop"));
        assertEquals(Key.key("my_plugin", "caf_"), ZMenuKeys.fileKey("My Plugin", "café"));
    }

    @Test
    void inventoryReferencesDefaultToZMenuAndPlainNamesMatchAnyNamespace() {
        assertEquals(Key.key("zmenu", "shop"), ZMenuKeys.inventoryKey("Shop"));
        assertEquals(Key.key("myplugin", "my_shop"), ZMenuKeys.inventoryKey("MyPlugin:My Shop"));

        assertTrue(ZMenuKeys.matches(Key.key("myplugin", "shop"), "Shop"), "a plain name matches any plugin");
        assertTrue(ZMenuKeys.matches(Key.key("myplugin", "shop"), "myplugin:shop"));
        assertFalse(ZMenuKeys.matches(Key.key("myplugin", "shop"), "zmenu:shop"), "a full key must match exactly");
    }

    @Test
    void inventoryPathKeysKeepTheFoldersAndReadEachNameAsAFileName() {
        assertEquals(Key.key("zmenu", "shop"), ZMenuKeys.inventoryPathKey("Shop"));
        assertEquals(Key.key("zmenu", "admin/my_shop"), ZMenuKeys.inventoryPathKey("Admin/My Shop"));
        assertEquals(Key.key("zmenu", "my-folder/caf_"), ZMenuKeys.inventoryPathKey("my-folder/café"));
        assertEquals(ZMenuKeys.fileKey("zMenu", "My Shop"), ZMenuKeys.inventoryPathKey("My Shop"), "a file of the folder itself keeps its key");

        assertEquals(Key.key("zmenu", "admin_shop"), ZMenuKeys.inventoryPathKey("admin\\shop"), "\"\\\" is not a separator");
        assertEquals(Key.key("zmenu", "../shop"), ZMenuKeys.inventoryPathKey("../shop"), "a path is not resolved");
        assertEquals(Key.key("zmenu", "admin_shop"), ZMenuKeys.inventoryKey("admin/shop"), "an inventory reference has no path");
    }

    @Test
    void inventoryPathsAreOnlyGivenToTheFilesOfASubFolder() {
        java.io.File folder = new java.io.File("inventories");
        assertEquals("admin/shop", ZMenuKeys.inventoryPath(folder, new java.io.File(folder, "admin/shop.yml")));
        assertEquals("a/b/My Shop", ZMenuKeys.inventoryPath(folder, new java.io.File(folder, "a/b/My Shop.yml")), "the names are kept as they are");
        assertEquals(null, ZMenuKeys.inventoryPath(folder, new java.io.File(folder, "shop.yml")), "a file of the folder itself has no path");
        assertEquals(null, ZMenuKeys.inventoryPath(folder, new java.io.File("other/admin/shop.yml")), "nor a file outside of it");
        assertEquals(null, ZMenuKeys.inventoryPath(folder, new java.io.File(folder, "admin/../shop.yml")), "the path of the file is resolved first");
    }

    @Test
    void parseReadsSpacesAndDashesAsUnderscores() {
        assertEquals(Key.key("zmenu", "play_animation"), ZMenuKeys.parse("Play Animation"));
        assertEquals(Key.key("zmenu", "play_animation"), ZMenuKeys.parse("play-animation"));
        assertNull(ZMenuKeys.tryParse(null));
        assertNull(ZMenuKeys.tryParse("  "));
    }

    @Test
    void parseReadsWhatAKeyCannotHoldAsUnderscores() {
        assertEquals(Key.key("zmenu", "shop_buy"), ZMenuKeys.parse("Shop+Buy"));
        assertEquals(Key.key("zmenu", "caf__menu"), ZMenuKeys.parse("Café Menu"));
        assertEquals(Key.key("addon_plugin", "thing"), ZMenuKeys.parse("Addon Plugin:thing"));
        assertEquals(Key.key("a", "b_c"), ZMenuKeys.parse("a:b:c"));
        assertEquals(Key.key("myplugin", "path/to.thing"), ZMenuKeys.parse("MyPlugin:path/to.thing"));
        assertEquals(ZMenuKeys.parse("not a key!"), ZMenuKeys.tryParse("NOT A KEY!"));
    }

    @Test
    void unregisterDropsTheEntryAndItsAliases() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        registry.register("zmenu", factory("sequential"));
        registry.alias("zmenu", ZMenuKeys.key("rows"), ZMenuKeys.key("sequential"));

        assertTrue(registry.unregister(ZMenuKeys.key("sequential")));

        assertFalse(registry.contains(ZMenuKeys.key("rows")));
        assertTrue(registry.owner(ZMenuKeys.key("rows")).isEmpty());
        assertEquals(0, registry.size());
        assertFalse(registry.unregister(ZMenuKeys.key("sequential")));
    }

    @Test
    void unregisterAllRemovesOnlyWhatTheOwnerRegistered() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        registry.register("zmenu", factory("sequential"));
        registry.register("addon", factory("glow"));
        registry.alias("addon", ZMenuKeys.key("rows"), ZMenuKeys.key("sequential"));

        assertEquals(2, registry.unregisterAll("addon"));

        assertTrue(registry.contains(ZMenuKeys.key("sequential")));
        assertFalse(registry.contains(ZMenuKeys.key("glow")));
        assertFalse(registry.contains(ZMenuKeys.key("rows")));
    }

    @Test
    void registerWithAliasesIsAllOrNothing() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        registry.register("zmenu", factory("rows"));

        assertThrows(RegistrationException.class, () -> registry.register("addon", factory("sequential"), List.of(ZMenuKeys.key("line"), ZMenuKeys.key("rows"))));

        assertFalse(registry.contains(ZMenuKeys.key("sequential")));
        assertFalse(registry.contains(ZMenuKeys.key("line")));
    }

    @Test
    void registerWithAliasesSkipsTheKeyAndRepeatedNames() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();

        registry.register("zmenu", factory("sequential"), List.of(ZMenuKeys.key("sequential"), ZMenuKeys.key("rows"), ZMenuKeys.key("rows")));

        assertEquals(Map.of(ZMenuKeys.key("rows"), ZMenuKeys.key("sequential")), registry.aliases());
    }

    @Test
    void freezeLeavesOpenRegistriesWritableAndOwnerCleanupOnlyTouchesThem() {
        RegistryType<SlotAnimationLoader> staticType = RegistryType.createStatic(ZMenuKeys.key("test_static"), SlotAnimationLoader.class);
        ZRegistryManager manager = new ZRegistryManager();
        manager.create(staticType);
        manager.writable(staticType).register("addon", factory("spiral"));
        manager.freezeStatic();

        manager.writable(Registries.SLOT_ANIMATION).register("addon", factory("glow"));
        assertThrows(RegistrationException.class, () -> manager.writable(staticType).register("addon", factory("wave")));
        assertThrows(RegistrationException.class, () -> manager.writable(staticType).replace("addon", factory("spiral")));

        assertEquals(1, manager.unregisterOpen("addon"));
        assertEquals(0, manager.registry(Registries.SLOT_ANIMATION).size());
        assertEquals(1, manager.registry(staticType).size());
    }

    @Test
    void aRegistryCreatedByAnAddonGoesWithItAndCanBeCreatedAgain() {
        RegistryType<SlotAnimationLoader> addonType = RegistryType.createOpen(ZMenuKeys.key("test_addon_owned"), SlotAnimationLoader.class);
        ZRegistryManager manager = new ZRegistryManager();
        manager.create(addonType, "addon");
        manager.writable(addonType).register("addon", factory("spiral"));

        manager.unregisterOwner("addon", SimpleRegistryTest.class.getClassLoader());
        assertTrue(manager.find(addonType.key()).isEmpty());

        manager.create(addonType, "addon");
        assertEquals(0, manager.registry(addonType).size());
    }

    @Test
    void theRegistryListenersOfADisabledAddonAreRemoved() {
        ZRegistryManager manager = new ZRegistryManager();
        List<Key> seen = new ArrayList<>();
        manager.listen(Registries.SLOT_ANIMATION, new RegistryListener<>() {
            @Override
            public void onRegister(@NotNull Key key, @NotNull SlotAnimationLoader value, @NotNull String owner) {
                seen.add(key);
            }
        });

        manager.unregisterOwner("addon", SimpleRegistryTest.class.getClassLoader());
        manager.writable(Registries.SLOT_ANIMATION).register("other", factory("glow"));
        assertTrue(seen.isEmpty());
    }

    @Test
    void slotAnimationsAcceptARegistrationAfterTheServerHasLoaded() {
        ZRegistryManager manager = new ZRegistryManager();
        manager.freezeStatic();

        manager.writable(Registries.SLOT_ANIMATION).register("late_addon", factory("spiral"));

        assertTrue(manager.registry(Registries.SLOT_ANIMATION).contains(ZMenuKeys.key("spiral")));
    }

    @Test
    void replaceKeepsTheAliasesAndChangesTheOwner() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        SlotAnimationLoader original = factory("sequential");
        registry.register("zmenu", original, List.of(ZMenuKeys.key("rows")));
        SlotAnimationLoader replacement = factory("sequential");

        assertSame(original, registry.replace("addon", replacement));

        assertSame(replacement, registry.get(ZMenuKeys.key("sequential")).orElseThrow());
        assertSame(replacement, registry.get(ZMenuKeys.key("rows")).orElseThrow());
        assertEquals("addon", registry.owner(ZMenuKeys.key("sequential")).orElseThrow());
        assertEquals(List.of(replacement), registry.values());
    }

    @Test
    void replacingAMissingKeyOrAnAliasThrows() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        registry.register("zmenu", factory("sequential"), List.of(ZMenuKeys.key("rows")));

        assertThrows(RegistrationException.class, () -> registry.replace("addon", factory("spiral")));
        assertThrows(RegistrationException.class, () -> registry.replace("addon", factory("rows")));
        assertFalse(registry.contains(ZMenuKeys.key("spiral")));
    }

    @Test
    void registerOrReplaceRegistersThenReplaces() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        SlotAnimationLoader first = factory("spiral");
        SlotAnimationLoader second = factory("spiral");

        registry.registerOrReplace("addon", first, List.of(ZMenuKeys.key("swirl")));
        registry.registerOrReplace("other", second, List.of(ZMenuKeys.key("swirl"), ZMenuKeys.key("twirl")));

        assertSame(second, registry.get(ZMenuKeys.key("spiral")).orElseThrow());
        assertEquals("other", registry.owner(ZMenuKeys.key("spiral")).orElseThrow());
        assertEquals("addon", registry.owner(ZMenuKeys.key("swirl")).orElseThrow());
        assertSame(second, registry.get(ZMenuKeys.key("twirl")).orElseThrow());
    }

    @Test
    void theReplacedEntryComesBackWhenTheReplacingOwnerIsRemoved() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        SlotAnimationLoader original = factory("spiral");
        registry.register("zmenu", original);
        registry.replace("addon", factory("spiral"));

        assertEquals(1, registry.unregisterAll("addon"));

        assertSame(original, registry.get(ZMenuKeys.key("spiral")).orElseThrow());
        assertEquals("zmenu", registry.owner(ZMenuKeys.key("spiral")).orElseThrow());
    }

    @Test
    void composeWrapsTheCurrentEntryAndRejectsAnotherKey() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        SlotAnimationLoader original = factory("spiral");
        registry.register("zmenu", original, List.of(ZMenuKeys.key("swirl")));
        List<SlotAnimationLoader> wrapped = new ArrayList<>();

        SlotAnimationLoader result = registry.compose("addon", ZMenuKeys.key("swirl"), current -> {
            wrapped.add(current);
            return factory("spiral");
        });

        assertEquals(List.of(original), wrapped);
        assertSame(result, registry.get(ZMenuKeys.key("swirl")).orElseThrow());
        assertEquals("addon", registry.owner(ZMenuKeys.key("spiral")).orElseThrow());
        assertThrows(RegistrationException.class, () -> registry.compose("addon", ZMenuKeys.key("spiral"), current -> factory("wave")));
        assertThrows(RegistrationException.class, () -> registry.compose("addon", ZMenuKeys.key("missing"), current -> current));
        assertSame(result, registry.get(ZMenuKeys.key("spiral")).orElseThrow());

        registry.unregisterAll("addon");
        assertSame(original, registry.get(ZMenuKeys.key("spiral")).orElseThrow());
    }

    @Test
    void anAddonRegistryGetsItsEntriesRemovedWhenTheAddonDisables() {
        RegistryType<SlotAnimationLoader> addonType = RegistryType.createOpen(Key.key("addon", "effects"), SlotAnimationLoader.class);
        ZRegistryManager manager = new ZRegistryManager();
        manager.create(addonType);
        manager.writable(addonType).register("addon", factory("glow"));
        manager.writable(addonType).register("other", factory("spark"));

        assertThrows(RegistrationException.class, () -> manager.create(RegistryType.createOpen(Key.key("addon", "effects"), SlotAnimationLoader.class)));
        assertEquals(1, manager.unregisterOpen("addon"));
        assertEquals(Set.of(ZMenuKeys.key("spark")), manager.registry(addonType).keys());
    }

    @Test
    void aListenerIsToldAboutRegisterReplaceAndUnregister() {
        ZRegistryManager manager = new ZRegistryManager();
        List<String> events = new ArrayList<>();
        Runnable stop = manager.listen(Registries.SLOT_ANIMATION, new RegistryListener<>() {
            @Override
            public void onRegister(@NotNull Key key, @NotNull SlotAnimationLoader value, @NotNull String owner) {
                events.add("register " + key.value() + " " + owner);
            }

            @Override
            public void onReplace(@NotNull Key key, @NotNull SlotAnimationLoader previous, @NotNull SlotAnimationLoader value, @NotNull String owner) {
                events.add("replace " + key.value() + " " + owner);
            }

            @Override
            public void onUnregister(@NotNull Key key, @NotNull SlotAnimationLoader value) {
                events.add("unregister " + key.value());
            }
        });
        WritableRegistry<SlotAnimationLoader> registry = manager.writable(Registries.SLOT_ANIMATION);

        registry.register("zmenu", factory("spiral"), List.of(ZMenuKeys.key("swirl")));
        registry.replace("addon", factory("spiral"));
        registry.compose("addon", ZMenuKeys.key("spiral"), current -> factory("spiral"));
        registry.unregisterAll("addon");
        registry.unregister(ZMenuKeys.key("spiral"));
        stop.run();
        registry.register("zmenu", factory("wave"));

        assertEquals(List.of("register spiral zmenu", "register swirl zmenu", "replace spiral addon", "replace spiral addon", "replace spiral zmenu",
                "unregister spiral"), events);
    }

    @Test
    void copyIsWritableAndIndependent() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        registry.register("zmenu", factory("spiral"));
        registry.freeze();

        SimpleRegistry<SlotAnimationLoader> copy = registry.copy();
        copy.register("zmenu", factory("wave"));

        assertTrue(copy.contains(ZMenuKeys.key("spiral")));
        assertFalse(registry.contains(ZMenuKeys.key("wave")));
        assertEquals("zmenu", copy.owner(ZMenuKeys.key("spiral")).orElseThrow());
    }

    @Test
    void registersAndReadsByKeyAndOwner() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        SlotAnimationLoader spiral = registry.register("zmenu", factory("spiral"));

        assertSame(spiral, registry.get(ZMenuKeys.key("spiral")).orElseThrow());
        assertEquals("zmenu", registry.owner(ZMenuKeys.key("spiral")).orElseThrow());
        assertTrue(registry.containsValue(spiral));
        assertEquals(1, registry.size());
    }

    @Test
    void duplicateKeyNamesBothOwners() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        registry.register("first", factory("spiral"));

        RegistrationException exception = assertThrows(RegistrationException.class, () -> registry.register("second", factory("spiral")));

        assertTrue(exception.getMessage().contains("first"));
        assertTrue(exception.getMessage().contains("second"));
    }

    @Test
    void aliasResolvesToTheEntryWithoutDuplicatingIt() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        SlotAnimationLoader sequential = registry.register("zmenu", factory("sequential"));
        registry.alias("zmenu", ZMenuKeys.key("rows"), ZMenuKeys.key("sequential"));

        assertSame(sequential, registry.get(ZMenuKeys.key("rows")).orElseThrow());
        assertEquals(1, registry.size());
        assertThrows(RegistrationException.class, () -> registry.register("other", factory("rows")));
        assertThrows(RegistrationException.class, () -> registry.alias("zmenu", ZMenuKeys.key("x"), ZMenuKeys.key("missing")));
    }

    @Test
    void frozenRegistryRejectsRegistrationButStillReads() {
        SimpleRegistry<SlotAnimationLoader> registry = newRegistry();
        registry.register("zmenu", factory("spiral"));
        registry.freeze();

        assertThrows(RegistrationException.class, () -> registry.register("late", factory("wave")));
        assertFalse(registry.contains(ZMenuKeys.key("wave")));
        assertTrue(registry.get(ZMenuKeys.key("spiral")).isPresent());
    }

    @Test
    void aNewManagerHasEmptyRegistriesUntilThePluginFillsThem() {
        KeyedRegistry<SlotAnimationLoader> registry = new ZRegistryManager().registry(Registries.SLOT_ANIMATION);

        assertEquals(0, registry.size());
    }
}
