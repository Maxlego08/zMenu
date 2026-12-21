package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import fr.maxlego08.menu.api.rule.MaterialTag;
import fr.maxlego08.menu.loader.rules.TagRuleLoader;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaterialTagRegistryTest {

    private static Tag<Material> tag(String name) {
        return new Tag<>() {
            @Override
            public boolean isTagged(@NotNull Material item) {
                return false;
            }

            @Override
            public @NotNull Set<Material> getValues() {
                return Set.of();
            }

            @Override
            public @NotNull NamespacedKey getKey() {
                return new NamespacedKey("test", name);
            }
        };
    }

    @Test
    void aTagIsFoundByTheNamesUsersWrite() {
        ZRegistryManager registries = new ZRegistryManager();
        Tag<Material> wool = tag("wool");
        MaterialTag registered = registries.writable(Registries.MATERIAL_TAG).register("zMenu", MaterialTag.of("WOOL", wool));

        assertEquals(Key.key("zmenu", "wool"), registered.key());
        for (String written : new String[]{"WOOL", "wool", "Wool", "zmenu:wool"}) {
            assertSame(wool, registries.registry(Registries.MATERIAL_TAG).get(ZMenuKeys.parse(written)).orElseThrow().tag(), written);
        }
        assertEquals(Key.key("zmenu", "logs_that_burn"), MaterialTag.of("LOGS_THAT_BURN", tag("logs")).key());
    }

    @Test
    void theTagRuleReadsTheRegistry() {
        ZRegistryManager registries = new ZRegistryManager();
        TagRuleLoader loader = new TagRuleLoader(() -> registries);
        Map<String, Object> configuration = Map.of("tags", List.of("WOOL", "gems"));

        assertNull(loader.load(configuration));

        registries.writable(Registries.MATERIAL_TAG).register("MyAddon", MaterialTag.of("gems", tag("gems")));
        assertNotNull(loader.load(configuration));
        assertNull(loader.load(Map.of("tags", List.of("unknown"))));
    }

    @Test
    void anAddonReplacesATagOfZMenu() {
        ZRegistryManager registries = new ZRegistryManager();
        WritableRegistry<MaterialTag> registry = registries.writable(Registries.MATERIAL_TAG);
        Tag<Material> original = tag("wool");
        Tag<Material> custom = tag("custom_wool");
        registry.register("zMenu", MaterialTag.of("WOOL", original));

        registry.replace("MyAddon", MaterialTag.of("wool", custom));
        assertSame(custom, registries.registry(Registries.MATERIAL_TAG).get(ZMenuKeys.parse("WOOL")).orElseThrow().tag());

        registries.unregisterOpen("MyAddon");
        assertSame(original, registries.registry(Registries.MATERIAL_TAG).get(ZMenuKeys.parse("WOOL")).orElseThrow().tag());
        assertTrue(registries.registry(Registries.MATERIAL_TAG).owner(ZMenuKeys.parse("wool")).filter("zMenu"::equals).isPresent());
    }
}
