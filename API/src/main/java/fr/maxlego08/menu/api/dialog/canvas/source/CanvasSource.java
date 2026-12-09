package fr.maxlego08.menu.api.dialog.canvas.source;

import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

/**
 * Entries a plugin gives to the canvas {@code list} widget, by key: {@code entries: { source: "myhomes:homes" }}.
 * Registered in {@link fr.maxlego08.menu.api.registry.Registries#CANVAS_SOURCE} through
 * {@link fr.maxlego08.menu.api.MenuPlugin#registerAddon}, from the plugin's {@code onLoad} so the dialogs find it when
 * they load.
 * <p>
 * Implement {@link CanvasListSource} to give every entry (zMenu filters and pages them), or {@link CanvasPagedSource}
 * to give one page at a time (large lists). A source is called on the player's thread each time a canvas is drawn,
 * once per draw: it must not block, so slow data is loaded before the dialog is opened or kept in a cache.
 *
 * @since 1.2.0.0
 */
public interface CanvasSource extends Keyed {

    /**
     * The icons the items of the entries can draw, so the resource pack holds them. Every vanilla item by default; a
     * source giving its own glyphs (a custom item) adds them with {@link CanvasIcons#plus}.
     *
     * @return the icons
     */
    default @NotNull CanvasIcons icons() {
        return CanvasIcons.allItems();
    }
}
