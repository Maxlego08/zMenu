package fr.maxlego08.menu.dialog.canvas.source;

import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasIcons;
import fr.maxlego08.menu.dialog.canvas.glyph.MinecraftItemGlyphProvider;
import fr.maxlego08.menu.dialog.canvas.icon.ModelData;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * The icons of the items of list entries: the vanilla texture of a material, and the glyphs a source declares.
 */
public final class EntryIcons {

    /**
     * Drawn for an entry whose item has no icon in the pack.
     */
    public static final String DEFAULT_GLYPH = "minecraft:item/barrier";

    private EntryIcons() {
    }

    /**
     * @param material An item material.
     * @return The references its vanilla icon may have, in order: {@code minecraft-item:<key>} (the icon baked
     * from its model, or its texture), then {@code minecraft:item/<key>} and {@code minecraft:block/<key>}.
     */
    public static @NotNull List<String> vanillaReferences(@NotNull Material material) {
        String key = material.getKey().getKey().toLowerCase(Locale.ROOT);
        return List.of(MinecraftItemGlyphProvider.reference(key), "minecraft:item/" + key, "minecraft:block/" + key);
    }

    /**
     * @param stack An item.
     * @return The references its icon may have, in order: {@code minecraft-item:<model>[<data>]} when it has a
     * {@code custom_model_data}, {@code minecraft-item:<model>} when it has an {@code item_model} other than its
     * material's, then {@link #vanillaReferences(Material)}.
     */
    public static @NotNull List<String> references(@NotNull ItemStack stack) {
        List<String> references = new ArrayList<>(5);
        NamespacedKey model = stack.hasItemMeta() && stack.getItemMeta().hasItemModel() ? stack.getItemMeta().getItemModel() : null;
        ModelData data = ModelData.of(stack);
        if (!data.isEmpty()) {
            String item = model != null ? model.asString() : stack.getType().getKey().getKey().toLowerCase(Locale.ROOT);
            references.add(MinecraftItemGlyphProvider.reference(item + data.suffix()));
        }
        if (model != null && !model.equals(stack.getType().getKey())) references.add(MinecraftItemGlyphProvider.reference(model.asString()));
        references.addAll(vanillaReferences(stack.getType()));
        return references;
    }

    /**
     * Resolves the icons of a source, without reporting the ones that do not exist.
     *
     * @param icons    The icons the source declares.
     * @param resolver Resolves a glyph reference.
     * @return The icons, each once, and the default glyph.
     */
    public static @NotNull List<ResolvedGlyph> resolve(@NotNull CanvasIcons icons, @NotNull Function<String, Optional<ResolvedGlyph>> resolver) {
        Map<String, ResolvedGlyph> resolved = new LinkedHashMap<>();
        if (icons.vanillaItems()) {
            for (Material material : Material.values()) {
                if (material.isLegacy() || !material.isItem() || material.isAir()) continue;
                for (String reference : vanillaReferences(material)) {
                    Optional<ResolvedGlyph> glyph = resolver.apply(reference);
                    if (glyph.isPresent()) {
                        resolved.putIfAbsent(reference, glyph.get());
                        break;
                    }
                }
            }
        }
        for (String reference : icons.glyphs()) resolver.apply(reference).ifPresent(glyph -> resolved.putIfAbsent(reference, glyph));
        resolver.apply(DEFAULT_GLYPH).ifPresent(glyph -> resolved.putIfAbsent(DEFAULT_GLYPH, glyph));
        return new ArrayList<>(resolved.values());
    }
}
