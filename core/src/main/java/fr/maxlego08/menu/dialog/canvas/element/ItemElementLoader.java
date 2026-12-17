package fr.maxlego08.menu.dialog.canvas.element;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.dialog.button.body.DialogCanvasBody;
import fr.maxlego08.menu.api.dialog.canvas.CanvasElement;
import fr.maxlego08.menu.api.dialog.canvas.CanvasElementLoader;
import fr.maxlego08.menu.api.dialog.canvas.RealItemPose;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.item.MaterialLoader;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.dialog.canvas.glyph.MaterialGlyphProvider;
import fr.maxlego08.menu.dialog.canvas.glyph.MinecraftItemGlyphProvider;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Reads {@link ItemElement}s, written {@code type: item}.
 */
public final class ItemElementLoader implements CanvasElementLoader {

    private static final Set<String> KEYS = Set.of("type", "x", "y", "y-values", "item", "glyph", "glyph-values", "glyph-default", "height", "rotation", "show-amount", "render",
            "actions", "click-requirement", "refresh", "click");
    private static final ThreadLocal<int[]> SOURCE_TEMPLATES_DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    /**
     * Loads the template of a list fed by a source, where {@code item: entry} is allowed.
     *
     * @param loading Loads the template.
     * @param <T>     The template.
     * @return The template.
     */
    public static <T> T inSourceTemplate(@NotNull Supplier<T> loading) {
        int[] depth = SOURCE_TEMPLATES_DEPTH.get();
        depth[0]++;
        try {
            return loading.get();
        } finally {
            depth[0]--;
        }
    }

    @Override
    public @NotNull Key key() {
        return ZMenuKeys.key("item");
    }

    @Override
    public @NotNull CanvasElement load(@NotNull MenuPlugin plugin, @NotNull String name, @NotNull ConfigurationSection section, @NotNull String source) {
        ElementSections.rejectUnknownKeys(section, KEYS, name, source);
        boolean entryItem = ItemElement.ENTRY.equalsIgnoreCase(section.getString("item", ""));
        if (entryItem && SOURCE_TEMPLATES_DEPTH.get()[0] == 0) {
            throw ElementSections.error(name, source, "has item: entry, which only works in the template of a list with entries: { source: ... }");
        }
        if (!entryItem && !section.isConfigurationSection("item")) {
            throw ElementSections.error(name, source, "needs an item section, in the zMenu item format (or item: entry in a list template)");
        }
        if (!(section.getRoot() instanceof YamlConfiguration configuration) || section.getCurrentPath() == null) {
            throw ElementSections.error(name, source, "must be read from a YAML file");
        }
        String path = section.getCurrentPath();
        File file = new File(source);

        Function<Key, Optional<MaterialLoader>> loaders = key -> plugin.getInventoryManager().getRegistries().registry(Registries.MATERIAL_LOADER).get(key);
        PackValue glyph;
        if (entryItem) {
            glyph = section.contains("glyph") ? PackValue.read(section, "glyph", null, UnaryOperator.identity(), name, source) : null;
        } else {
            String material = section.getString("item.material", "");
            String itemModel = section.getString("item.item-model", "");
            String defaultGlyph;
            if (!itemModel.isBlank() && !itemModel.contains("%")) {
                defaultGlyph = MinecraftItemGlyphProvider.reference(itemModel.toLowerCase(Locale.ROOT));
            } else if (pluginMaterial(material)) {
                defaultGlyph = MaterialGlyphProvider.reference(material);
            } else {
                defaultGlyph = material.isBlank() || material.contains(":") || material.contains("%") ? null
                        : MinecraftItemGlyphProvider.reference(material.toLowerCase(Locale.ROOT));
            }
            if (defaultGlyph == null && !section.contains("glyph")) {
                throw ElementSections.error(name, source, "needs a glyph: its material " + material + " has no vanilla item texture zMenu can guess"
                        + " (a placeholder material needs glyph with glyph-values)");
            }
            glyph = PackValue.read(section, "glyph", defaultGlyph, UnaryOperator.identity(), name, source);
        }

        Integer height = section.contains("height") ? ElementSections.requireInt(section, "height", name, source) : null;
        if (height != null && (height < 1 || height > PanelElementLoader.MAX_HEIGHT)) {
            throw ElementSections.error(name, source, "needs a height from 1 to " + PanelElementLoader.MAX_HEIGHT);
        }

        MenuItem item = entryItem ? null : plugin.getItemStackService().load(configuration, path + ".item", file);
        ButtonService buttonManager = plugin.getButtonManager();
        List<Action> actions;
        List<Requirement> clickRequirements;
        try {
            actions = buttonManager.loadActions(configuration, path + ".actions", file);
            clickRequirements = buttonManager.loadRequirements(configuration, path + ".click-requirement", file);
        } catch (InventoryException exception) {
            throw ElementSections.error(name, source, "has invalid actions or requirements: " + exception.getMessage());
        }
        ClickValue click = ClickValue.read(plugin, section, name, source);
        PositionValue x = PositionValue.readX(section, "x", name, source);
        PositionValue y = PositionValue.readY(section, "y", name, source);
        Supplier<Key> realModel = realModel(section, entryItem, x, y, height, loaders, name, source);
        List<Integer> rotation = rotation(section, realModel != null, name, source);

        return new ItemElement(name, x, y, item, glyph, height, section.getBoolean("show-amount", true), actions, clickRequirements,
                section.getBoolean("refresh", false), click, realModel, section.getString("item.playerHead", section.getString("item.player-head")), rotation);
    }

    /**
     * Reads {@code rotation}: three angles in degrees, only for a real item.
     */
    private static @Nullable List<Integer> rotation(@NotNull ConfigurationSection section, boolean real, @NotNull String name, @NotNull String source) {
        if (!section.contains("rotation")) return null;
        if (!real) throw ElementSections.error(name, source, "has rotation, which only a real item (render: item) uses");
        List<?> values = section.getList("rotation");
        if (values == null || values.size() != 3 || !values.stream().allMatch(value -> value instanceof Number)) {
            throw ElementSections.error(name, source, "needs rotation as three angles in degrees: [x, y, z]");
        }
        return values.stream().map(value -> (int) Math.round(((Number) value).doubleValue())).toList();
    }

    /**
     * Reads {@code render}: {@code glyph} (the default) or {@code item}, the real item drawn by the client. Its
     * default is the canvas's {@code item-render}. A real item needs an item whose model is known without a
     * placeholder, a fixed position and a height of 16: when {@code render: item} is written and one is missing
     * it is an error, when it comes from the canvas the element keeps its glyph.
     *
     * @return Gives the item model drawn as a real item, or null to draw the glyph. The model of a material of a
     * plugin is asked each time the pack is generated.
     */
    private static @Nullable Supplier<Key> realModel(@NotNull ConfigurationSection section, boolean entryItem, @NotNull PositionValue x, @NotNull PositionValue y,
                                                     @Nullable Integer height, @NotNull Function<Key, Optional<MaterialLoader>> loaders,
                                                     @NotNull String name, @NotNull String source) {
        boolean written = section.contains("render");
        String render = written ? section.getString("render", "") : canvasItemRender(section);
        if (render.equalsIgnoreCase("glyph")) return null;
        if (!render.equalsIgnoreCase("item")) {
            throw ElementSections.error(name, source, "has render: " + render + ", which is glyph or item");
        }
        String problem;
        Supplier<Key> model = null;
        if (entryItem) {
            problem = "an entry item of a list";
        } else if (x.fixed() == null || y.fixed() == null) {
            problem = "a position with a placeholder";
        } else if (height != null && (height < RealItemPose.MIN_SIZE || height > RealItemPose.MAX_SIZE)) {
            problem = "a height outside " + RealItemPose.MIN_SIZE + " to " + RealItemPose.MAX_SIZE;
        } else {
            model = itemModel(section, loaders);
            problem = model == null ? "an item whose model has a placeholder (item-model or material)" : null;
        }
        if (problem == null) return model;
        if (written) throw ElementSections.error(name, source, "has render: item, which cannot draw " + problem + ": remove it to draw the glyph");
        return null;
    }

    private static @NotNull String canvasItemRender(@NotNull ConfigurationSection section) {
        ConfigurationSection elements = section.getParent();
        ConfigurationSection canvas = elements == null ? null : elements.getParent();
        return canvas == null ? "glyph" : canvas.getString("item-render", "glyph");
    }

    private static @Nullable Supplier<Key> itemModel(@NotNull ConfigurationSection section, @NotNull Function<Key, Optional<MaterialLoader>> loaders) {
        String itemModel = section.getString("item.item-model", "");
        String material = section.getString("item.material", "");
        if (itemModel.isBlank() && pluginMaterial(material)) return () -> pluginModel(material, loaders);
        String reference = !itemModel.isBlank() ? itemModel : material.contains(":") ? "" : material;
        if (reference.isBlank() || reference.contains("%")) return null;
        reference = reference.toLowerCase(Locale.ROOT);
        if (!Key.parseable(reference)) return null;
        Key key = Key.key(reference);
        return () -> key;
    }

    /**
     * @return True when the material is written as {@code <loader>:<material>}, such as
     * {@code itemsadder:iasurvival:chili_powder}, without placeholders. Its loader is only looked for when the pack is
     * generated: when its plugin is missing the checker reports its glyph, and the rest of the canvas is drawn.
     */
    private static boolean pluginMaterial(@NotNull String material) {
        int colon = material.indexOf(':');
        return colon > 0 && colon < material.length() - 1 && !material.contains("%");
    }

    /**
     * @return The item model of the item the plugin builds now, or null while it does not know the item.
     */
    private static @Nullable Key pluginModel(@NotNull String material, @NotNull Function<Key, Optional<MaterialLoader>> loaders) {
        ItemStack stack = MaterialGlyphProvider.item(material, loaders);
        if (stack == null) return null;
        NamespacedKey model = stack.hasItemMeta() && stack.getItemMeta().hasItemModel() ? stack.getItemMeta().getItemModel() : null;
        if (model == null) model = stack.getType().getKey();
        return Key.key(model.getNamespace(), model.getKey());
    }
}
