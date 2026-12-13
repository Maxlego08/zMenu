package fr.maxlego08.menu.api.dialog.canvas;

import net.kyori.adventure.key.Key;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * An element of a canvas that can be drawn as a real item: the client draws the item itself, exact and animated,
 * instead of a baked icon. The canvas adds one dialog {@code item} body per real item after its own body, and the
 * generated pack moves each item from its body's slot onto its place on the canvas.
 * <p>
 * The element keeps its click area and tooltip on the canvas, and does not draw its icon when
 * {@link #isDrawn(CanvasRenderContext, String)} says the real item is shown.
 *
 * @since 1.2.0.0
 */
public interface RealItemElement {

    /**
     * The item model of an item that draws nothing: the body of a real item that is hidden for a player, so the
     * bodies after it keep their place.
     */
    Key EMPTY_ITEM_MODEL = Key.key("zmenu", "real/empty");

    /**
     * Returns the item model drawn as a real item.
     *
     * @return The item model, such as {@code minecraft:stone}, or null when the element is drawn as an icon.
     */
    @Nullable Key realItemModel();

    /**
     * Returns the x of the item on the canvas.
     *
     * @return The canvas x of the left edge of the 16 pixel item.
     */
    int realItemX();

    /**
     * Returns the y of the item on the canvas.
     *
     * @return The canvas y of the top edge of the 16 pixel item.
     */
    int realItemY();

    /**
     * Returns the item drawn for a player.
     *
     * @param context The drawing of the canvas.
     * @return The item, or null when nothing is drawn for this player.
     */
    @Nullable ItemStack realItemStack(@NotNull CanvasRenderContext context);

    /**
     * Tells whether an element is drawn as a real item in this drawing of the canvas.
     *
     * @param context The drawing of the canvas.
     * @param element The name of the element.
     * @return True if the canvas adds the real item, so the element does not draw its icon.
     */
    static boolean isDrawn(@NotNull CanvasRenderContext context, @NotNull String element) {
        return context.scope().<Set<String>>cached(RealItemElement.class, Set::of).contains(element);
    }
}
