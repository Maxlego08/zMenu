package fr.maxlego08.menu.dialog.canvas.source;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasSource;
import fr.maxlego08.menu.api.registry.Registries;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Finds the {@link CanvasSource}s widgets read.
 */
public final class CanvasSources {

    private CanvasSources() {
    }

    /**
     * @param plugin The plugin, or null when the widget was made without one.
     * @param key    The key of the source.
     * @return The source registered with the key.
     */
    public static @NotNull Optional<CanvasSource> find(@Nullable MenuPlugin plugin, @Nullable Key key) {
        if (plugin == null || key == null) return Optional.empty();
        return plugin.getInventoryManager().getRegistries().registry(Registries.CANVAS_SOURCE).get(key);
    }
}
