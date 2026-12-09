package fr.maxlego08.menu.api.dialog.canvas.source;

import org.jetbrains.annotations.NotNull;

/**
 * A source giving one page at a time, for lists too large to build whole each time a canvas is drawn. It filters
 * itself with {@link CanvasListQuery#filter()}: a list using it cannot set {@code filter-on}. It cannot feed the
 * options of a dropdown, which needs every option.
 *
 * @since 1.2.0.0
 */
public interface CanvasPagedSource extends CanvasSource {

    /**
     * Gives one page of entries, already filtered by the source.
     *
     * @param query the player, the data of the opening, the filter text, the page (from 1) and the page size
     * @return the entries of the page and the number of entries of every page, so the page count stays right
     */
    @NotNull CanvasPage page(@NotNull CanvasListQuery query);
}
