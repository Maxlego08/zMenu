package fr.maxlego08.menu.api.dialog.builder;

import org.jetbrains.annotations.NotNull;

/**
 * Starts the elements of a canvas, for {@link CanvasBodyBuilder#add(CanvasElementBuilder)}. Each takes the name of the
 * element: its key in the canvas, which its click handlers use.
 *
 * @since 1.2.0.0
 */
public final class Canvas {

    private Canvas() {
    }

    /**
     * @param type the {@code type} of an element: a built-in one, a widget ({@code toggle}, {@code slider},
     *             {@code confirm}...) or one an addon registered
     * @param name the name of the element
     * @return the element
     */
    public static @NotNull CanvasElementBuilder element(@NotNull String type, @NotNull String name) {
        return new CanvasElementBuilder(type, name);
    }

    /**
     * @return an image stretched from a texture, its border kept: {@link CanvasElementBuilder#texture},
     * {@link CanvasElementBuilder#border}
     */
    public static @NotNull CanvasElementBuilder panel(@NotNull String name) {
        return element("panel", name);
    }

    /**
     * @return a glyph: {@link CanvasElementBuilder#glyph}
     */
    public static @NotNull CanvasElementBuilder image(@NotNull String name) {
        return element("image", name);
    }

    /**
     * @return a text: {@link CanvasElementBuilder#text}
     */
    public static @NotNull CanvasElementBuilder text(@NotNull String name) {
        return element("text", name);
    }

    /**
     * @return a clickable area with an optional glyph and text
     */
    public static @NotNull CanvasElementBuilder button(@NotNull String name) {
        return element("button", name);
    }

    /**
     * @return an item with its real tooltip: {@link CanvasElementBuilder#item} or
     * {@link CanvasElementBuilder#fromEntry()}
     */
    public static @NotNull CanvasElementBuilder item(@NotNull String name) {
        return element("item", name);
    }

    /**
     * @return a row of children: {@link CanvasElementBuilder#add}
     */
    public static @NotNull CanvasElementBuilder row(@NotNull String name) {
        return element("row", name);
    }

    /**
     * @return a column of children: {@link CanvasElementBuilder#add}
     */
    public static @NotNull CanvasElementBuilder column(@NotNull String name) {
        return element("column", name);
    }

    /**
     * @return a list with pages, drawing a template for each entry: {@link CanvasElementBuilder#source},
     * {@link CanvasElementBuilder#template}
     */
    public static @NotNull CanvasElementBuilder list(@NotNull String name) {
        return element("list", name);
    }
}
