package fr.maxlego08.menu.common.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Breaks the lore lines wider than a width into several, between words, for {@code lore-wrap}. Widths are the ones of
 * {@link TooltipCentering#width}: the client's default font, so another font or a resource pack can make the result
 * approximate.
 */
public final class LoreWrapping {

    /**
     * The narrowest width accepted: a few letters, below which the lines make no sense.
     */
    public static final int MIN_WIDTH = 20;

    /**
     * The number of lines the game accepts in a lore.
     */
    private static final int MAX_LINES = 256;

    private LoreWrapping() {
    }

    /**
     * Breaks the lines of a lore.
     *
     * @param lore  the lore, already rendered
     * @param width the width of a line in pixels, 0 or less to leave the lore as it is
     * @return the lore itself when every line fits, else a new one
     */
    public static @NotNull List<Component> wrap(@NotNull List<Component> lore, int width) {
        if (width <= 0) return lore;
        List<Component> wrapped = null;
        for (int index = 0; index < lore.size(); index++) {
            Component line = lore.get(index);
            if (TooltipCentering.width(line) <= width) {
                if (wrapped != null) wrapped.add(line);
                continue;
            }
            if (wrapped == null) wrapped = new ArrayList<>(lore.subList(0, index));
            wrapped.addAll(TextWrapping.wrap(TextWrapping.pieces(line, true), LoreWrapping::advance, width, true));
        }
        if (wrapped == null) return lore;
        return wrapped.size() > MAX_LINES ? wrapped.subList(0, MAX_LINES) : wrapped;
    }

    private static double advance(TextWrapping.Piece piece) {
        if (piece.other() != null) return TooltipCentering.width(piece.other());
        return DefaultFontInfo.advance(piece.codepoint(), piece.style().decoration(TextDecoration.BOLD) == TextDecoration.State.TRUE);
    }
}
