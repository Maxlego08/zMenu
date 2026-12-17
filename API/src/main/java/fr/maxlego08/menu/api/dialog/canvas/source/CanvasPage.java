package fr.maxlego08.menu.api.dialog.canvas.source;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * One page of a {@link CanvasPagedSource}.
 *
 * @param entries the entries of the page, at most the page size
 * @param total   the number of entries of every page together, after filtering
 * @since 1.2.0.0
 */
public record CanvasPage(@NotNull List<CanvasEntry> entries, int total) {

    /**
     * Copies the entries; a total below the number of entries is raised to it.
     *
     * @param entries the entries of the page
     * @param total   the number of entries of every page together
     */
    public CanvasPage {
        entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
        total = Math.max(total, entries.size());
    }
}
