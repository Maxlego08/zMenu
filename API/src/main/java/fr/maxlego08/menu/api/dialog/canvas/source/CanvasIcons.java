package fr.maxlego08.menu.api.dialog.canvas.source;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * The icons the items of a {@link CanvasSource} can draw. A canvas image needs its copies in the resource pack before
 * players join, so the icons are declared: an icon outside them draws the default glyph, with the item's real tooltip.
 * <p>
 * {@link #allItems()} is every item material whose vanilla {@code item/} or {@code block/} texture exists, about 1,400.
 * Its copies point at the client's own textures (no image in the pack) and are shared by every dialog drawing them at
 * the same height inside its text line: a list costs one set per row it shows.
 *
 * @param vanillaItems whether every vanilla item is included
 * @param glyphs       other glyph references, such as {@code nexo:ruby}
 * @since 1.2.0.0
 */
public record CanvasIcons(boolean vanillaItems, @NotNull Set<String> glyphs) {

    private static final CanvasIcons NONE = new CanvasIcons(false, Set.of());
    private static final CanvasIcons ALL_ITEMS = new CanvasIcons(true, Set.of());

    /**
     * Copies the glyph references.
     *
     * @param vanillaItems whether every vanilla item is included
     * @param glyphs       other glyph references
     */
    public CanvasIcons {
        glyphs = Set.copyOf(Objects.requireNonNull(glyphs, "glyphs"));
    }

    /**
     * Returns the icons of a source without icons.
     *
     * @return no icon: entries draw the default glyph
     */
    public static @NotNull CanvasIcons none() {
        return NONE;
    }

    /**
     * Returns the icons of every vanilla item.
     *
     * @return every vanilla item
     */
    public static @NotNull CanvasIcons allItems() {
        return ALL_ITEMS;
    }

    /**
     * Returns the icons of some glyphs.
     *
     * @param glyphs glyph references, such as {@code minecraft:item/diamond_sword} or {@code nexo:ruby}
     * @return only these glyphs
     */
    public static @NotNull CanvasIcons of(@NotNull Collection<String> glyphs) {
        return new CanvasIcons(false, Set.copyOf(glyphs));
    }

    /**
     * Adds glyphs to these icons.
     *
     * @param glyphs glyph references to add
     * @return these icons and the glyphs
     */
    @Contract(pure = true)
    public @NotNull CanvasIcons plus(@NotNull Collection<String> glyphs) {
        Set<String> all = new LinkedHashSet<>(this.glyphs);
        all.addAll(glyphs);
        return new CanvasIcons(this.vanillaItems, all);
    }
}
