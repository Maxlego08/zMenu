package fr.maxlego08.menu.dialog.canvas.glyph;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.dialog.canvas.GlyphProvider;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import fr.maxlego08.menu.api.item.MaterialLoader;
import fr.maxlego08.menu.dialog.canvas.source.EntryIcons;
import net.kyori.adventure.key.Key;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.util.Optional;
import java.util.function.Function;

/**
 * The icon of an item of a material loader, {@code material:<loader>:<material>}, such as
 * {@code material:itemsadder:iasurvival:chili_powder} or {@code material:nexo:ruby}: the loader builds the item
 * ({@link MaterialLoader#icon(String)}) and the icon is the one of its {@code item_model} and
 * {@code custom_model_data}, as for a list entry ({@link EntryIcons#references(ItemStack)}). It is resolved when the
 * pack is generated, so a plugin that loads its items later gets its icons at the next generation.
 */
public final class MaterialGlyphProvider implements GlyphProvider {

    /**
     * The prefix of the glyph references of this provider.
     */
    public static final String PREFIX = "material";

    private final Function<Key, Optional<MaterialLoader>> loaders;
    private final Function<String, Optional<ResolvedGlyph>> glyphs;

    /**
     * @param loaders Finds a material loader by its key.
     * @param glyphs  Resolves the glyph references of the item.
     */
    public MaterialGlyphProvider(@NotNull Function<Key, Optional<MaterialLoader>> loaders, @NotNull Function<String, Optional<ResolvedGlyph>> glyphs) {
        this.loaders = loaders;
        this.glyphs = glyphs;
    }

    /**
     * @param material A material written with its loader, such as {@code itemsadder:iasurvival:chili_powder}.
     * @return Its glyph reference.
     */
    public static @NotNull String reference(@NotNull String material) {
        return PREFIX + ":" + material;
    }

    /**
     * @param material A material written with its loader, such as {@code nexo:ruby}.
     * @param loaders  Finds a material loader by its key.
     * @return The item the loader builds for it without a player, or null.
     */
    public static @Nullable ItemStack item(@NotNull String material, @NotNull Function<Key, Optional<MaterialLoader>> loaders) {
        int colon = material.indexOf(':');
        if (colon <= 0 || colon == material.length() - 1) return null;
        Optional<MaterialLoader> loader;
        try {
            loader = loaders.apply(ZMenuKeys.parse(material.substring(0, colon)));
        } catch (RuntimeException exception) {
            return null;
        }
        if (loader.isEmpty()) return null;
        try {
            ItemStack stack = loader.get().icon(material.substring(colon + 1));
            return stack == null || stack.getType().isAir() ? null : stack;
        } catch (RuntimeException | LinkageError exception) {
            return null;
        }
    }

    @Override
    public @NotNull Key key() {
        return ZMenuKeys.parse(PREFIX);
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public @NotNull Optional<ResolvedGlyph> resolve(@NotNull String path) {
        ItemStack stack = item(path, this.loaders);
        if (stack == null) return Optional.empty();
        for (String reference : EntryIcons.references(stack)) {
            Optional<ResolvedGlyph> glyph = this.glyphs.apply(reference);
            if (glyph.isPresent()) return glyph;
        }
        return Optional.empty();
    }

    /**
     * The glyphs of this provider are those of {@code minecraft-item} and {@code minecraft}, which read their own
     * textures.
     */
    @Override
    public @NotNull Optional<BufferedImage> readTexture(@NotNull Key texture) {
        return Optional.empty();
    }
}
