package fr.maxlego08.menu.dialog.canvas;

import fr.maxlego08.menu.api.dialog.canvas.CanvasBuilder;
import fr.maxlego08.menu.api.dialog.canvas.GlyphCell;
import fr.maxlego08.menu.api.dialog.canvas.HAlign;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import fr.maxlego08.menu.dialog.canvas.pack.CanvasLayout;
import fr.maxlego08.menu.dialog.canvas.pack.GlyphVariant;
import fr.maxlego08.menu.dialog.canvas.pack.HitboxGlyphs;
import fr.maxlego08.menu.dialog.canvas.pack.SpaceFont;
import fr.maxlego08.menu.dialog.canvas.text.CanvasTextFont;
import fr.maxlego08.menu.dialog.canvas.text.TextFonts;
import fr.maxlego08.menu.dialog.canvas.text.TextMeasurer;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEventSource;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.Style;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * Lays a canvas out on the lines of a {@code plain_message} body.
 * <p>
 * Each element is drawn on the text line set with {@link #line(int)} (the first by default): it moves the
 * cursor to its x with space characters, then draws itself in the font of its y inside that line, which
 * places it vertically. Elements are drawn in the order they were added, line after line. Click areas are
 * always on the first line. Every line ends at exactly the canvas width, so the client, which centres each
 * line on its own, gives every line the same left edge.
 * <p>
 * The body is made wider than the canvas because the client wraps a line as soon as the cursor passes
 * the body width minus 8 pixels, even if a later character moves it back.
 */
public final class ZCanvasBuilder implements CanvasBuilder {

    public static final int MAX_WIDTH = 1014;
    private static final int LINE_HEIGHT = 9;
    private static final int BODY_PADDING = 10;
    private static final int MAX_BODY_WIDTH = 1024;
    private static final int BODY_WIDTH_STEP = 16;

    private final int width;
    private final int height;
    private final CanvasLayout layout;
    private final TextFonts textFonts;
    private final Consumer<String> missing;
    private final boolean rowClicks;
    private final List<Drawing> drawings = new ArrayList<>();
    private final List<Area> areas = new ArrayList<>();
    private final Map<Integer, List<Drawing>> lineDrawings = new TreeMap<>();
    private int line;

    public ZCanvasBuilder(int width, int height, @NotNull CanvasLayout layout, @NotNull TextFonts textFonts, @NotNull Consumer<String> missing) {
        this(width, height, layout, textFonts, missing, false);
    }

    /**
     * @param rowClicks True for a client older than 1.21.11, which finds a click by its line and its
     *                  distance from the start of the line: each line then starts with invisible spaces
     *                  carrying the click events of the areas crossing it.
     */
    public ZCanvasBuilder(int width, int height, @NotNull CanvasLayout layout, @NotNull TextFonts textFonts, @NotNull Consumer<String> missing, boolean rowClicks) {
        this.width = Math.clamp(width, 1, MAX_WIDTH);
        this.height = Math.max(1, height);
        this.layout = layout;
        this.textFonts = textFonts;
        this.missing = missing;
        this.rowClicks = rowClicks;
    }

    @Override
    public int width() {
        return this.width;
    }

    @Override
    public int height() {
        return this.height;
    }

    @Override
    public @NotNull CanvasBuilder line(int line) {
        this.line = Math.clamp(line, 0, this.lineCount() - 1);
        return this;
    }

    private @NotNull List<Drawing> target() {
        return this.line == 0 ? this.drawings : this.lineDrawings.computeIfAbsent(this.line, key -> new ArrayList<>());
    }

    @Override
    public boolean hasGlyph(@NotNull ResolvedGlyph glyph, int y) {
        int top = y - this.line * LINE_HEIGHT;
        if (glyph.hasNativeGlyph() && top == glyph.nativeY()) return true;
        List<List<GlyphCell>> rows = glyph.rows();
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            for (GlyphCell cell : rows.get(rowIndex)) {
                if (this.layout.glyph(new GlyphVariant(cell, top + rowIndex * glyph.rowHeight())) == null) return false;
            }
        }
        return true;
    }

    @Override
    public @NotNull CanvasBuilder glyph(@NotNull ResolvedGlyph glyph, int x, int y) {
        int canvasTop = y == Integer.MIN_VALUE ? (glyph.hasNativeGlyph() ? glyph.nativeY() : 0) : y;
        int top = canvasTop - this.line * LINE_HEIGHT;
        boolean nativeGlyph = glyph.hasNativeGlyph() && top == glyph.nativeY();

        List<List<GlyphCell>> rows = glyph.rows();
        List<Drawing> drawn = new ArrayList<>(rows.size());
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            List<GlyphCell> row = rows.get(rowIndex);
            if (row.isEmpty()) continue;
            int rowTop = top + rowIndex * glyph.rowHeight();
            int[] offsets = glyph.cellOffsets(row);

            TextComponent.Builder content = nativeGlyph ? Component.text() : null;
            StringBuilder characters = nativeGlyph ? null : new StringBuilder();
            int cursor = 0;
            for (int index = 0; index < row.size(); index++) {
                GlyphCell cell = row.get(index);
                if (nativeGlyph) {
                    content.append(space(offsets[index] - cursor));
                    content.append(Component.text(cell.nativeChar()).font(cell.nativeFont()));
                    content.append(space(-1));
                } else {
                    String character = this.layout.glyph(new GlyphVariant(cell, rowTop));
                    if (character == null) {
                        this.missing.accept("glyph " + glyph.reference() + " at y " + (rowTop + this.line * LINE_HEIGHT));
                        return this;
                    }
                    characters.append(SpaceFont.encode(offsets[index] - cursor)).append(character).append(SpaceFont.encode(-1));
                }
                cursor = offsets[index] + cell.advance() - 1;
            }
            drawn.add(nativeGlyph ? new Drawing(x, content.build(), cursor) : new Drawing(x, CanvasLayout.canvasFont(rowTop), characters.toString(), cursor));
        }
        this.target().addAll(drawn);
        return this;
    }

    @Override
    public @NotNull CanvasBuilder text(@NotNull Component text, @NotNull String font, int x, int y) {
        int top = y - this.line * LINE_HEIGHT;
        CanvasTextFont textFont = this.textFont(font, top);
        if (textFont == null) return this;
        this.target().add(new Drawing(x, Component.text().font(CanvasTextFont.fontKey(font, top)).append(text).build(), TextMeasurer.measure(text, textFont)));
        return this;
    }

    @Override
    public @NotNull CanvasBuilder text(@NotNull Component text, @NotNull String font, int x, int y, int width, @NotNull HAlign align) {
        int top = y - this.line * LINE_HEIGHT;
        CanvasTextFont textFont = this.textFont(font, top);
        if (textFont == null) return this;
        Component fitted = TextMeasurer.fit(text, textFont, width);
        double textWidth = TextMeasurer.measure(fitted, textFont);
        this.target().add(new Drawing(x + align.offset(width, textWidth), Component.text().font(CanvasTextFont.fontKey(font, top)).append(fitted).build(), textWidth));
        return this;
    }

    @Override
    public @NotNull CanvasBuilder area(int x, int y, int width, int height, @Nullable ClickEvent click, @Nullable HoverEventSource<?> hover) {
        if (width < 1 || height < 1 || (click == null && hover == null)) return this;

        StringBuilder characters = new StringBuilder();
        String back = SpaceFont.encode(-1);
        for (GlyphCell cell : HitboxGlyphs.cells(width, height)) {
            String character = this.layout.glyph(new GlyphVariant(cell, y));
            if (character == null) {
                this.missing.accept("click area of " + width + "x" + height + " at y " + y);
                return this;
            }
            characters.append(character).append(back);
        }
        Style style = Style.style().clickEvent(click).hoverEvent(hover).font(CanvasLayout.canvasFont(y)).build();
        this.areas.add(new Area(x, y, width, height, Component.text(characters.toString(), style), style.font(null)));
        return this;
    }

    private CanvasTextFont textFont(@NotNull String font, int y) {
        CanvasTextFont textFont = this.textFonts.get(font);
        if (textFont == null || !this.layout.hasText(font, y)) {
            this.missing.accept("font " + font + " at y " + y);
            return null;
        }
        return textFont;
    }

    @Override
    public @NotNull List<Component> wrap(@NotNull Component text, @NotNull String font, int width, boolean words, int maxLines, boolean ellipsis) {
        CanvasTextFont textFont = this.textFonts.get(font);
        if (textFont == null) return List.of(text);
        return TextMeasurer.wrap(text, textFont, width, words, maxLines, ellipsis);
    }

    @Override
    public double measure(@NotNull Component text, @NotNull String font) {
        CanvasTextFont textFont = this.textFonts.get(font);
        return textFont == null ? 0 : TextMeasurer.measure(text, textFont);
    }

    @Override
    public @NotNull Component build() {
        TextComponent.Builder root = Component.text().shadowColor(ShadowColor.none());
        LineWriter writer = new LineWriter(root);

        if (this.rowClicks) this.appendRowClicks(writer, 0);
        int end = this.lineEnd();
        double cursor = 0;
        for (Drawing drawing : this.drawings) {
            writer.space(drawing.x() - cursor);
            writer.drawing(drawing);
            cursor = drawing.x() + drawing.advance();
        }
        for (Area area : this.areas) {
            writer.space(area.x() - cursor);
            writer.component(area.content());
            cursor = area.x() + area.width();
        }
        writer.space(end - cursor);

        int lines = this.lineCount();
        for (int line = 1; line < lines; line++) {
            writer.component(Component.newline());
            boolean filled = this.rowClicks && this.appendRowClicks(writer, line);
            List<Drawing> inline = this.lineDrawings.getOrDefault(line, List.of());
            if (inline.isEmpty()) {
                if (filled) {
                    writer.space(end);
                } else {
                    writer.space(1);
                    writer.space(-1);
                }
                continue;
            }
            double lineCursor = 0;
            for (Drawing drawing : inline) {
                writer.space(drawing.x() - lineCursor);
                writer.drawing(drawing);
                lineCursor = drawing.x() + drawing.advance();
            }
            writer.space(end - lineCursor);
        }
        writer.flush();
        return root.build();
    }

    /**
     * Writes the lines of a canvas with as few components as it can: cursor moves and glyph rows that follow each
     * other go into one text in one font. Every canvas font holds the space characters too, so moves join the
     * glyph row before or after them; moves alone are written in {@link SpaceFont#KEY}. A styled or text
     * component ends the text being written.
     */
    private static final class LineWriter {

        private final TextComponent.Builder root;
        private final StringBuilder text = new StringBuilder();
        private Key font;

        private LineWriter(@NotNull TextComponent.Builder root) {
            this.root = root;
        }

        private void space(double pixels) {
            String characters = SpaceFont.encode(pixels);
            if (characters.isEmpty()) return;
            if (this.font == null) this.font = SpaceFont.KEY;
            this.text.append(characters);
        }

        private void drawing(@NotNull Drawing drawing) {
            if (drawing.font() == null) {
                this.component(drawing.content());
                return;
            }
            if (this.font != null && !this.font.equals(drawing.font())) {
                if (this.font.equals(SpaceFont.KEY)) this.font = drawing.font();
                else this.flush();
            }
            this.font = drawing.font();
            this.text.append(drawing.characters());
        }

        private void component(@NotNull Component component) {
            this.flush();
            this.root.append(component);
        }

        private void flush() {
            if (this.font == null) return;
            this.root.append(Component.text(this.text.toString()).font(this.font));
            this.text.setLength(0);
            this.font = null;
        }
    }

    private int lineCount() {
        return (int) Math.ceil(this.height / (double) LINE_HEIGHT);
    }

    @Override
    public @NotNull CanvasBuilder inline(@NotNull Component content, double advance, int x, int line) {
        if (line < 0 || line >= this.lineCount()) {
            this.missing.accept("line " + line + ", outside the " + this.lineCount() + " lines of the canvas");
            return this;
        }
        Drawing drawing = new Drawing(x, content, advance);
        if (line == 0) {
            this.drawings.add(drawing);
        } else {
            this.lineDrawings.computeIfAbsent(line, key -> new ArrayList<>()).add(drawing);
        }
        return this;
    }

    /**
     * Writes, at the start of a line, invisible spaces from the left edge to the right edge of the canvas,
     * each carrying the style of the last area covering it on this line, then moves back to the left edge.
     * An area is on the lines it mostly covers ({@link #onLine(int, int, int)}), so it is not one line too tall
     * for a pixel. The client centers each line by its width, so a line holding only these spaces then gets the
     * width of the other lines. The first line is always written when the canvas has areas: the client reads only the first
     * text reaching the mouse, and these spaces hide the click glyphs of every area, written on that line too.
     *
     * @return True if the line received anything.
     */
    private boolean appendRowClicks(@NotNull LineWriter writer, int line) {
        List<Area> crossing = this.areas.stream().filter(area -> onLine(area.y(), area.height(), line)).toList();
        if (crossing.isEmpty() && (line != 0 || this.areas.isEmpty())) return false;

        TreeSet<Integer> edges = new TreeSet<>(List.of(0, this.width));
        for (Area area : crossing) {
            edges.add(Math.clamp(area.x(), 0, this.width));
            edges.add(Math.clamp(area.x() + area.width(), 0, this.width));
        }

        Integer start = null;
        for (int edge : edges) {
            if (start != null && edge > start) {
                Style style = Style.empty();
                for (Area area : crossing) {
                    if (area.x() <= start && start < area.x() + area.width()) style = area.style();
                }
                writer.component(Component.text(SpaceFont.encode(edge - start), style).font(SpaceFont.KEY));
            }
            start = edge;
        }
        writer.space(-this.width);
        return true;
    }

    /**
     * @param y      The top of an area.
     * @param height Its height.
     * @param line   A line of the canvas.
     * @return Whether a client finding clicks by line gives the area this line: when it covers at least half of
     * it, or half of itself for an area smaller than a line.
     */
    static boolean onLine(int y, int height, int line) {
        int top = line * LINE_HEIGHT;
        int covered = Math.min(y + height, top + LINE_HEIGHT) - Math.max(y, top);
        return covered > 0 && covered * 2 >= Math.min(LINE_HEIGHT, height);
    }

    /**
     * @return The furthest any line goes while it is drawn. An image or a click area advances one pixel past
     * its right edge before stepping back, so each counts one more pixel.
     */
    private double peak() {
        double peak = this.width;
        double cursor = 0;
        for (Drawing drawing : this.drawings) {
            peak = Math.max(peak, Math.max(cursor, drawing.x()));
            cursor = drawing.x() + drawing.advance();
            peak = Math.max(peak, cursor + 1);
        }
        for (Area area : this.areas) {
            peak = Math.max(peak, Math.max(cursor, area.x() + area.width() + 1));
            cursor = area.x() + area.width();
        }
        for (List<Drawing> line : this.lineDrawings.values()) {
            double lineCursor = 0;
            for (Drawing drawing : line) {
                peak = Math.max(peak, Math.max(lineCursor, drawing.x()));
                lineCursor = drawing.x() + drawing.advance();
                peak = Math.max(peak, lineCursor + 1);
            }
        }
        return peak;
    }

    /**
     * Where every line ends. The client counts the lines of a body by splitting its text again at the width
     * of its longest line, so a line that goes past where the lines end, even for a pixel, adds an empty line
     * to the body. Every line therefore ends at the furthest any line goes, at least one pixel past the
     * canvas, and all lines keep the same width.
     *
     * @return The x where every line ends.
     */
    private int lineEnd() {
        return Math.max(this.width + 1, (int) Math.ceil(this.peak()));
    }

    @Override
    public int bodyWidth() {
        int overflow = Math.max(0, this.lineEnd() - this.width - 1);
        return bodyWidth(this.width, (overflow + BODY_WIDTH_STEP - 1) / BODY_WIDTH_STEP);
    }

    /**
     * The width of the {@code plain_message} body of a canvas, which is also the width of the outline the
     * client draws around it after a click. What is drawn past the right edge widens it by steps of
     * {@value #BODY_WIDTH_STEP} pixels, so the widths a canvas can have are few and known in advance.
     *
     * @param width The width of the canvas.
     * @param steps The number of steps past its right edge.
     * @return The width of the body.
     */
    public static int bodyWidth(int width, int steps) {
        return Math.min(MAX_BODY_WIDTH, width + BODY_PADDING + steps * BODY_WIDTH_STEP);
    }

    private static @NotNull Component space(double pixels) {
        String characters = SpaceFont.encode(pixels);
        return characters.isEmpty() ? Component.empty() : Component.text(characters).font(SpaceFont.KEY);
    }

    /**
     * Something drawn on a line: a component, or characters in a canvas font, which also holds the space
     * characters, so the {@link LineWriter} can join them with the cursor moves around them.
     *
     * @param x          Where it starts.
     * @param content    The component, or null for characters.
     * @param font       The canvas font of the characters, or null for a component.
     * @param characters The characters, or null for a component.
     * @param advance    How far it moves the cursor.
     */
    private record Drawing(double x, @Nullable Component content, @Nullable Key font, @Nullable String characters, double advance) {

        private Drawing(double x, @NotNull Component content, double advance) {
            this(x, content, null, null, advance);
        }

        private Drawing(double x, @NotNull Key font, @NotNull String characters, double advance) {
            this(x, null, font, characters, advance);
        }
    }

    private record Area(int x, int y, int width, int height, @NotNull Component content, @NotNull Style style) {
    }
}
