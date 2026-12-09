package fr.maxlego08.menu.api.dialog.canvas.source;

import fr.maxlego08.menu.api.dialog.canvas.CanvasRenderContext;
import fr.maxlego08.menu.api.menu.open.OpenData;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * What a {@link CanvasSource} is asked for.
 *
 * @param player  the player the canvas is drawn for
 * @param data    the data the dialog was opened with ({@code %open_<key>%})
 * @param context the canvas being drawn, to resolve placeholders
 * @param filter  the filter text of the list, resolved, in lower case; empty when the list does not filter
 * @param page    the page asked for, from 1; for a {@link CanvasListSource} the page the player sees
 * @param perPage the number of entries a page shows
 * @since 1.2.0.0
 */
public record CanvasListQuery(@NotNull Player player, @NotNull OpenData data, @NotNull CanvasRenderContext context, @NotNull String filter, int page,
                              int perPage) {
}
