package fr.maxlego08.menu.common.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.Style;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Breaks a text into lines that fit a width, whatever font measures it: the canvases and the item lores share it.
 */
public final class TextWrapping {

    private TextWrapping() {
    }

    /**
     * Breaks pieces into lines.
     * <p>
     * In word mode, a line breaks at its last space, and a word wider than the width is broken where it
     * passes it. In character mode, a line breaks at the character that passes the width. A line feed always
     * breaks. Spaces at the end of a line and at the start of a broken line are dropped, and styles carry on
     * to the next line.
     *
     * @param pieces   the text, see {@link #pieces}
     * @param advance  the width of a piece, its style included
     * @param maxWidth the width of a line
     * @param words    true to break between words, false to break between characters
     * @return the lines, at least one
     */
    public static @NotNull List<Component> wrap(@NotNull List<Piece> pieces, @NotNull ToDoubleFunction<Piece> advance, double maxWidth, boolean words) {
        List<List<Piece>> lines = new ArrayList<>();
        List<Piece> current = new ArrayList<>();
        double width = 0;
        int lastSpace = -1;
        boolean wrapped = false;

        for (Piece piece : pieces) {
            if (piece.is('\n')) {
                lines.add(current);
                current = new ArrayList<>();
                width = 0;
                lastSpace = -1;
                wrapped = false;
                continue;
            }
            if (piece.is(' ') && current.isEmpty() && wrapped) continue;

            double pieceWidth = advance.applyAsDouble(piece);
            if (width + pieceWidth > maxWidth && !current.isEmpty()) {
                if (piece.is(' ')) {
                    lines.add(current);
                    current = new ArrayList<>();
                    width = 0;
                    lastSpace = -1;
                    wrapped = true;
                    continue;
                }
                if (words && lastSpace >= 0) {
                    List<Piece> rest = new ArrayList<>(current.subList(lastSpace + 1, current.size()));
                    lines.add(new ArrayList<>(current.subList(0, lastSpace)));
                    current = rest;
                    width = 0;
                    for (Piece kept : current) width += advance.applyAsDouble(kept);
                } else {
                    lines.add(current);
                    current = new ArrayList<>();
                    width = 0;
                }
                lastSpace = -1;
                wrapped = true;
                if (width + pieceWidth > maxWidth && !current.isEmpty()) {
                    lines.add(current);
                    current = new ArrayList<>();
                    width = 0;
                }
            }
            current.add(piece);
            width += pieceWidth;
            if (piece.is(' ')) lastSpace = current.size() - 1;
        }
        lines.add(current);

        List<Component> result = new ArrayList<>(lines.size());
        for (List<Piece> line : lines) result.add(component(trimEnd(line)));
        return result;
    }

    /**
     * Splits a text into its characters, each with its whole style.
     *
     * @param text      the text
     * @param keepOther true to keep what is not text (a translation, a key, a sprite) as one piece, false to drop it
     * @return the pieces, in order
     */
    public static @NotNull List<Piece> pieces(@NotNull Component text, boolean keepOther) {
        List<Piece> pieces = new ArrayList<>();
        collect(text, Style.empty(), keepOther, pieces);
        return pieces;
    }

    private static void collect(@NotNull Component component, @NotNull Style parent, boolean keepOther, @NotNull List<Piece> pieces) {
        Style style = component.style().merge(parent, Style.Merge.Strategy.IF_ABSENT_ON_TARGET);
        if (component instanceof TextComponent textComponent) {
            textComponent.content().codePoints().forEach(codepoint -> pieces.add(new Piece(codepoint, style, null)));
        } else if (keepOther) {
            pieces.add(new Piece(0, style, component.children(List.of()).style(style)));
        }
        for (Component child : component.children()) collect(child, style, keepOther, pieces);
    }

    private static @NotNull List<Piece> trimEnd(@NotNull List<Piece> line) {
        int end = line.size();
        while (end > 0 && line.get(end - 1).is(' ')) end--;
        return line.subList(0, end);
    }

    private static @NotNull Component component(@NotNull List<Piece> line) {
        TextComponent.Builder builder = Component.text();
        StringBuilder run = new StringBuilder();
        Style style = Style.empty();
        for (Piece piece : line) {
            if (!run.isEmpty() && (piece.other() != null || !style.equals(piece.style()))) {
                builder.append(Component.text(run.toString(), style));
                run.setLength(0);
            }
            if (piece.other() != null) {
                builder.append(piece.other());
                continue;
            }
            style = piece.style();
            run.appendCodePoint(piece.codepoint());
        }
        if (!run.isEmpty()) builder.append(Component.text(run.toString(), style));
        return builder.build();
    }

    /**
     * What a line never breaks: a character, or a component that is not text.
     *
     * @param codepoint the character, 0 for a component that is not text
     * @param style     its style, its parents' included
     * @param other     the component that is not text, without its children, null for a character
     */
    public record Piece(int codepoint, @NotNull Style style, @Nullable Component other) {

        boolean is(char character) {
            return this.other == null && this.codepoint == character;
        }
    }
}
