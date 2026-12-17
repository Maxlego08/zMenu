package fr.maxlego08.menu.dialog.canvas.source;

import fr.maxlego08.menu.api.dialog.canvas.CanvasVariants;
import fr.maxlego08.menu.api.dialog.canvas.RealItemPose;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.function.Supplier;

/**
 * The variants of the template of a list fed by a source: everything goes to the variants of the canvas, and
 * {@link #entryIcons()} gives the source's icons.
 */
public final class EntryIconVariants implements CanvasVariants {

    private final CanvasVariants variants;
    private final Supplier<? extends Collection<ResolvedGlyph>> icons;
    private Collection<ResolvedGlyph> resolved;

    /**
     * @param variants The variants of the canvas.
     * @param icons    Gives the icons of the source, asked once.
     */
    public EntryIconVariants(@NotNull CanvasVariants variants, @NotNull Supplier<? extends Collection<ResolvedGlyph>> icons) {
        this.variants = variants;
        this.icons = icons;
    }

    @Override
    public @NotNull Collection<ResolvedGlyph> entryIcons() {
        if (this.resolved == null) this.resolved = this.icons.get();
        return this.resolved;
    }

    @Override
    public void entryIcon(@NotNull ResolvedGlyph glyph, int y) {
        this.variants.entryIcon(glyph, y);
    }

    @Override
    public void glyph(@NotNull ResolvedGlyph glyph, int y) {
        this.variants.glyph(glyph, y);
    }

    @Override
    public void text(@NotNull String font, int y) {
        this.variants.text(font, y);
    }

    @Override
    public void area(int y, int width, int height) {
        this.variants.area(y, width, height);
    }

    @Override
    public void realItem(@NotNull Key item, int dx, int dy) {
        this.variants.realItem(item, dx, dy);
    }

    @Override
    public void realItem(@NotNull Key item, int dx, int dy, @NotNull RealItemPose pose) {
        this.variants.realItem(item, dx, dy, pose);
    }

    @Override
    public ResolvedGlyph resolve(@NotNull String reference) {
        return this.variants.resolve(reference);
    }

    @Override
    public int canvasWidth() {
        return this.variants.canvasWidth();
    }

    @Override
    public int canvasHeight() {
        return this.variants.canvasHeight();
    }

    @Override
    public void beginOverlay() {
        this.variants.beginOverlay();
    }

    @Override
    public void endOverlay() {
        this.variants.endOverlay();
    }
}
