package fr.maxlego08.menu;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.dialog.canvas.GlyphCell;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import fr.maxlego08.menu.api.item.MaterialLoader;
import fr.maxlego08.menu.dialog.canvas.glyph.MaterialGlyphProvider;
import fr.maxlego08.menu.dialog.canvas.icon.ModelData;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MaterialGlyphProviderTest {

    private static final GlyphCell CELL = new GlyphCell(Key.key("zmenu", "font/canvas/known.png"), 1, 1, 0, 0, 16, 16, 16, 16, null, null, 0);

    @BeforeAll
    static void init() {
        MockBukkit.mock();
    }

    @AfterAll
    static void tearDown() {
        MockBukkit.unmock();
    }

    private static final class Loader extends MaterialLoader {

        private final Map<String, ItemStack> items;

        Loader(Map<String, ItemStack> items) {
            super("plugin");
            this.items = items;
        }

        @Override
        public @Nullable ItemStack load(@NotNull Player player, @Nullable YamlConfiguration configuration, @NotNull String path, @NotNull String materialString) {
            return this.icon(materialString);
        }

        @Override
        public @Nullable ItemStack icon(@NotNull String material) {
            ItemStack stack = this.items.get(material);
            return stack == null ? null : stack.clone();
        }
    }

    private static ItemStack withData(float value) {
        ItemStack stack = new ItemStack(Material.STICK);
        stack.editMeta(meta -> {
            CustomModelDataComponent data = meta.getCustomModelDataComponent();
            data.setFloats(List.of(value));
            meta.setCustomModelDataComponent(data);
        });
        return stack;
    }

    private static ItemStack withModel(String model) {
        ItemStack stack = new ItemStack(Material.PAPER);
        stack.editMeta(meta -> meta.setItemModel(NamespacedKey.fromString(model)));
        return stack;
    }

    private static List<String> asked(Map<String, ItemStack> items, String material, String known) {
        Loader loader = new Loader(items);
        List<String> asked = new ArrayList<>();
        MaterialGlyphProvider provider = new MaterialGlyphProvider(key -> key.equals(ZMenuKeys.parse("plugin")) ? Optional.of(loader) : Optional.empty(),
                reference -> {
                    asked.add(reference);
                    return reference.equals(known) ? Optional.of(new ResolvedGlyph(reference, List.of(CELL), false)) : Optional.empty();
                });
        Optional<ResolvedGlyph> glyph = provider.resolve(material);
        asked.add(glyph.map(ResolvedGlyph::reference).orElse("none"));
        return asked;
    }

    @Test
    void anItemWithCustomModelDataTakesItsIconFirst() {
        Map<String, ItemStack> items = Map.of("pack:chili", withData(10000));
        assertEquals(List.of("minecraft-item:stick[cmd=10000]", "minecraft-item:stick[cmd=10000]"), asked(items, "plugin:pack:chili", "minecraft-item:stick[cmd=10000]"));
        assertEquals(List.of("minecraft-item:stick[cmd=10000]", "minecraft-item:stick", "minecraft-item:stick"), asked(items, "plugin:pack:chili", "minecraft-item:stick"));
        assertEquals(ModelData.ofFloat(10000), ModelData.of(items.get("pack:chili")));
        assertEquals(ModelData.NONE, ModelData.of(new ItemStack(Material.STICK)));
    }

    @Test
    void anItemWithAnItemModelTakesItsIcon() {
        Map<String, ItemStack> items = Map.of("ruby", withModel("nexo:ruby"));
        assertEquals(List.of("minecraft-item:nexo:ruby", "minecraft-item:nexo:ruby"), asked(items, "plugin:ruby", "minecraft-item:nexo:ruby"));
    }

    @Test
    void anUnknownItemOrLoaderHasNoIcon() {
        Map<String, ItemStack> items = Map.of("ruby", withModel("nexo:ruby"));
        assertEquals(List.of("none"), asked(items, "plugin:sapphire", "minecraft-item:nexo:ruby"));
        assertEquals(List.of("none"), asked(items, "other:ruby", "minecraft-item:nexo:ruby"));
        assertEquals(List.of("none"), asked(items, "ruby", "minecraft-item:nexo:ruby"));
        assertEquals(List.of("none"), asked(items, "plugin:", "minecraft-item:nexo:ruby"));
        assertNull(MaterialGlyphProvider.item("plugin:ruby", key -> {
            throw new IllegalStateException();
        }));
        assertEquals(Key.key("zmenu", "material"), new MaterialGlyphProvider(key -> Optional.empty(), reference -> Optional.empty()).key());
    }
}
