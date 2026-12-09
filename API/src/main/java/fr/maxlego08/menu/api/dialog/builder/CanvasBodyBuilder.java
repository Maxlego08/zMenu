package fr.maxlego08.menu.api.dialog.builder;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A canvas in the body of a dialog ({@code type: dialog-canvas}): its size, its fallback text and its elements, built
 * with {@link Canvas}.
 *
 * @since 1.2.0.0
 */
public final class CanvasBodyBuilder extends SectionBuilder<CanvasBodyBuilder> {

    private CanvasBodyBuilder(int width, int height) {
        this.set("type", "dialog-canvas");
        this.set("width", width);
        this.set("height", height);
    }

    /**
     * Starts a {@code dialog-canvas} body.
     *
     * @param width  the width in pixels, from 1 to 1014
     * @param height the height in pixels
     * @return a new canvas
     */
    public static @NotNull CanvasBodyBuilder builder(int width, int height) {
        return new CanvasBodyBuilder(width, height);
    }

    /**
     * Sets the fallback lines.
     *
     * @param lines the text shown instead of the canvas to a player without the resource pack, MiniMessage
     * @return this builder
     */
    public @NotNull CanvasBodyBuilder fallback(@NotNull String... lines) {
        return this.set("fallback", List.of(lines));
    }

    /**
     * Adds an element, drawn after the ones added before it.
     *
     * @param element the element
     * @return this builder
     */
    public @NotNull CanvasBodyBuilder add(@NotNull CanvasElementBuilder element) {
        return this.set("elements." + element.name(), element);
    }
}
