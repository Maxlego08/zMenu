package fr.maxlego08.menu.api.dialog.builder;

import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An element of a canvas, made by {@link Canvas}: its name, its {@code type} and its keys. The typed methods write the
 * keys their element types read; {@link #set(String, Object)} writes any other, so an addon's element type is built
 * the same way ({@link Canvas#element(String, String)}).
 *
 * @since 1.2.0.0
 */
public final class CanvasElementBuilder extends SectionBuilder<CanvasElementBuilder> {

    private final String name;

    CanvasElementBuilder(@NotNull String type, @NotNull String name) {
        if (name.isBlank() || name.indexOf('.') >= 0) throw new IllegalArgumentException("an element name cannot be empty or hold a dot: " + name);
        this.name = name;
        this.set("type", type);
    }

    /**
     * Returns the name of the element.
     *
     * @return the name of the element: its key in the canvas, the name its click handlers use
     */
    public @NotNull String name() {
        return this.name;
    }

    /**
     * Sets the position of the element.
     *
     * @param x the left edge, in pixels from the canvas's
     * @param y the top edge
     * @return this builder
     */
    public @NotNull CanvasElementBuilder at(int x, int y) {
        return this.set("x", x).set("y", y);
    }

    /**
     * Sets the size of the element, in pixels.
     *
     * @param width  the width
     * @param height the height
     * @return this builder
     */
    public @NotNull CanvasElementBuilder size(int width, int height) {
        return this.set("width", width).set("height", height);
    }

    /**
     * Sets the text of the element.
     *
     * @param text the text, MiniMessage ({@code text}, {@code button}, widgets)
     * @return this builder
     */
    public @NotNull CanvasElementBuilder text(@NotNull String text) {
        return this.set("text", text);
    }

    /**
     * Sets the glyph drawn by the element.
     *
     * @param glyph a glyph reference, such as {@code nexo:shop_button} or {@code widgets/arrow}
     * @return this builder
     */
    public @NotNull CanvasElementBuilder glyph(@NotNull String glyph) {
        return this.set("glyph", glyph);
    }

    /**
     * Sets the texture of a panel.
     *
     * @param texture the texture of a {@code panel}, in zMenu's resource pack folder
     * @return this builder
     */
    public @NotNull CanvasElementBuilder texture(@NotNull String texture) {
        return this.set("texture", texture);
    }

    /**
     * Sets the border of a panel, in pixels.
     *
     * @param border the border of a {@code panel} texture, kept unstretched
     * @return this builder
     */
    public @NotNull CanvasElementBuilder border(int border) {
        return this.set("border", border);
    }

    /**
     * Sets the tooltip shown when the element is hovered.
     *
     * @param lines the tooltip, MiniMessage
     * @return this builder
     */
    public @NotNull CanvasElementBuilder hover(@NotNull String... lines) {
        return this.set("hover", List.of(lines));
    }

    /**
     * Sets the actions of a click.
     *
     * @param actions zMenu actions run on a click, each a map as written in YAML
     * @return this builder
     */
    public @NotNull CanvasElementBuilder actions(@NotNull List<? extends Map<String, ?>> actions) {
        return this.set("actions", actions);
    }

    /**
     * Sets whether a click draws the dialog again.
     *
     * @param refresh true to draw the dialog again after a click
     * @return this builder
     */
    public @NotNull CanvasElementBuilder refresh(boolean refresh) {
        return this.set("refresh", refresh);
    }

    /**
     * Sets the item drawn by an {@code item} element.
     *
     * @param item the item of an {@code item} element, in the zMenu item format ({@code material}, {@code name}...)
     * @return this builder
     */
    public @NotNull CanvasElementBuilder item(@NotNull Map<String, ?> item) {
        return this.set("item", item);
    }

    /**
     * Draws the item of each entry of the list this {@code item} element is the template of.
     *
     * @return this builder
     */
    public @NotNull CanvasElementBuilder fromEntry() {
        return this.set("item", "entry");
    }

    /**
     * Feeds a list from a registered source.
     *
     * @param source the key of a {@code CanvasSource} feeding a {@code list}, such as {@code myhomes:homes}
     * @return this builder
     */
    public @NotNull CanvasElementBuilder source(@NotNull String source) {
        return this.set("entries", Map.of("source", source));
    }

    /**
     * Sets the size of a page of a list.
     *
     * @param perPage the entries a {@code list} shows per page
     * @return this builder
     */
    public @NotNull CanvasElementBuilder perPage(int perPage) {
        return this.set("per-page", perPage);
    }

    /**
     * Sets the size of a slot of a list, in pixels.
     *
     * @param width  the width of a slot of a {@code list}
     * @param height its height
     * @return this builder
     */
    public @NotNull CanvasElementBuilder slot(int width, int height) {
        return this.set("slot-width", width).set("slot-height", height);
    }

    /**
     * Sets the gap, in pixels.
     *
     * @param gap the space between the slots of a {@code list}, or the children of a {@code row} or {@code column}
     * @return this builder
     */
    public @NotNull CanvasElementBuilder gap(int gap) {
        return this.set("gap", gap);
    }

    /**
     * Sets the filter of a list.
     *
     * @param filter the text a {@code list} keeps its entries by, usually a {@code %canvas_<key>%}
     * @return this builder
     */
    public @NotNull CanvasElementBuilder filter(@NotNull String filter) {
        return this.set("filter", filter);
    }

    /**
     * Sets what the filter of a list is matched against.
     *
     * @param filterOn what the filter of a {@code list} is looked for in, such as {@code %entry% %entry_world%}
     * @return this builder
     */
    public @NotNull CanvasElementBuilder filterOn(@NotNull String filterOn) {
        return this.set("filter-on", filterOn);
    }

    /**
     * Sets the text of an empty list.
     *
     * @param emptyText the text a {@code list} shows without entries
     * @return this builder
     */
    public @NotNull CanvasElementBuilder emptyText(@NotNull String emptyText) {
        return this.set("empty-text", emptyText);
    }

    /**
     * Sets the template of a list.
     *
     * @param template the element a {@code list} draws for each entry
     * @return this builder
     */
    public @NotNull CanvasElementBuilder template(@NotNull CanvasElementBuilder template) {
        return this.set("template", template);
    }

    /**
     * The button of a {@code list} showing the previous page.
     *
     * @param x      the left edge of the button, in pixels from the list's
     * @param y      the top edge of the button
     * @param width  the width of the button
     * @param height the height of the button
     * @param text   the text of the button, MiniMessage
     * @return this builder
     */
    public @NotNull CanvasElementBuilder previous(int x, int y, int width, int height, @NotNull String text) {
        return this.set("previous", navigation(x, y, width, height, text));
    }

    /**
     * The button of a {@code list} showing the next page.
     *
     * @param x      the left edge of the button, in pixels from the list's
     * @param y      the top edge of the button
     * @param width  the width of the button
     * @param height the height of the button
     * @param text   the text of the button, MiniMessage
     * @return this builder
     */
    public @NotNull CanvasElementBuilder next(int x, int y, int width, int height, @NotNull String text) {
        return this.set("next", navigation(x, y, width, height, text));
    }

    private static @NotNull Map<String, Object> navigation(int x, int y, int width, int height, @NotNull String text) {
        Map<String, Object> navigation = new LinkedHashMap<>();
        navigation.put("x", x);
        navigation.put("y", y);
        navigation.put("width", width);
        navigation.put("height", height);
        navigation.put("text", text);
        return navigation;
    }

    /**
     * Adds a child to a {@code row}, a {@code column} or a {@code stack}.
     *
     * @param child the child
     * @return this builder
     */
    public @NotNull CanvasElementBuilder add(@NotNull CanvasElementBuilder child) {
        return this.set("children." + child.name(), child);
    }
}
