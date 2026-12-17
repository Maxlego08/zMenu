package fr.maxlego08.menu.api.dialog.canvas.source;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A source giving every entry: zMenu keeps the ones matching the list's {@code filter} and shows them a page at a time.
 *
 * <pre>{@code
 * public final class HomesSource implements CanvasListSource {
 *     public @NotNull Key key() { return Key.key("myhomes", "homes"); }
 *
 *     public @NotNull List<CanvasEntry> entries(@NotNull CanvasListQuery query) {
 *         return homes.cached(query.player()).stream()
 *                 .map(home -> CanvasEntry.builder(home.name()).field("world", home.world()).build())
 *                 .toList();
 *     }
 * }
 * }</pre>
 *
 * @since 1.2.0.0
 */
public interface CanvasListSource extends CanvasSource {

    /**
     * Gives every entry of the list; zMenu filters and pages them.
     *
     * @param query the player, the data of the opening, the canvas being drawn
     * @return the entries, in order
     */
    @NotNull List<CanvasEntry> entries(@NotNull CanvasListQuery query);
}
