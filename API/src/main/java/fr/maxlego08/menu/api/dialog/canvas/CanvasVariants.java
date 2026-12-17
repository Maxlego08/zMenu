package fr.maxlego08.menu.api.dialog.canvas;

import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/**
 * Collects what the resource pack must contain for a canvas to be drawn.
 * <p>
 * A bitmap glyph has a single vertical position per font, so every position an image or a text is
 * drawn at needs its own copy in the pack. Each element declares here the positions it can be drawn
 * at, before the pack is generated.
 */
public interface CanvasVariants {

    /**
     * Declares that a glyph can be drawn at a vertical position.
     *
     * @param glyph The glyph.
     * @param y     The canvas y of its top edge, from 0.
     */
    void glyph(@NotNull ResolvedGlyph glyph, int y);

    /**
     * Declares that a text font can be drawn at a vertical position.
     *
     * @param font The name of the font in {@code resource-pack/fonts.yml}, or {@code default}.
     * @param y    The canvas y of the top of the text, from 0.
     */
    void text(@NotNull String font, int y);

    /**
     * Declares a click area. An area is an invisible glyph of its size, so every size and position needs
     * one.
     *
     * @param y      The canvas y of its top edge, from 0.
     * @param width  Its width.
     * @param height Its height, from 1 to 256.
     */
    void area(int y, int width, int height);

    /**
     * Resolves a glyph reference for an element that declares its variants.
     *
     * @param reference The reference, such as {@code nexo:menu_items}.
     * @return The glyph, or null if it cannot be resolved yet.
     */
    ResolvedGlyph resolve(@NotNull String reference);

    /**
     * Returns the width of the canvas.
     *
     * @return The width of the canvas whose variants are collected, or 0 when it is not known. A canvas whose
     * width is a placeholder gives its default width.
     */
    default int canvasWidth() {
        return 0;
    }

    /**
     * Declares a real item: an item the client draws itself, moved from the slot of its dialog item body by an
     * offset. The pack holds an item definition for each item and offset. Ignored by default.
     *
     * @param item The item model, such as {@code minecraft:stone}.
     * @param dx   The offset to the right, in GUI pixels.
     * @param dy   The offset upwards, in GUI pixels.
     * @since 1.2.0.0
     */
    default void realItem(@NotNull Key item, int dx, int dy) {
    }

    /**
     * Declares a real item drawn with a size and rotation. By default, a {@link RealItemPose#DEFAULT} item is
     * declared with {@link #realItem(Key, int, int)} and any other is ignored.
     *
     * @param item The item model, such as {@code minecraft:player_head}.
     * @param dx   The offset of its centre to the right, in GUI pixels.
     * @param dy   The offset of its centre upwards, in GUI pixels.
     * @param pose Its size and rotation.
     * @since 1.2.0.0
     */
    default void realItem(@NotNull Key item, int dx, int dy, @NotNull RealItemPose pose) {
        if (pose.isDefault()) this.realItem(item, dx, dy);
    }

    /**
     * Returns the height of the canvas.
     *
     * @return The height of the canvas whose variants are collected, or 0 when it is not known.
     */
    default int canvasHeight() {
        return 0;
    }

    /**
     * The icons the items of the entries can show, for an element drawn in a list fed by a
     * {@link fr.maxlego08.menu.api.dialog.canvas.source.CanvasSource}: its
     * {@link fr.maxlego08.menu.api.dialog.canvas.source.CanvasSource#icons()}, resolved. Empty elsewhere.
     *
     * @return the icons
     * @since 1.2.0.0
     */
    default @NotNull Collection<ResolvedGlyph> entryIcons() {
        return List.of();
    }

    /**
     * Declares that one of the {@link #entryIcons()} can be drawn at a vertical position. The pack holds them like
     * any glyph; the checker counts them as one set per position inside a text line instead of one by one.
     *
     * @param glyph The icon.
     * @param y     The canvas y of its top edge, from 0.
     * @since 1.2.0.0
     */
    default void entryIcon(@NotNull ResolvedGlyph glyph, int y) {
        this.glyph(glyph, y);
    }

    /**
     * Marks the start of what {@link CanvasElement#renderOverlay} draws, until {@link #endOverlay()}. The pack
     * places each element on a text line of its own (see {@link CanvasBuilder#line(int)}), one for its first
     * pass and one for its overlay pass, so it needs to know which images belong to which. Calls may nest.
     */
    default void beginOverlay() {
    }

    /**
     * Marks the end of what {@link CanvasElement#renderOverlay} draws, see {@link #beginOverlay()}.
     */
    default void endOverlay() {
    }
}
