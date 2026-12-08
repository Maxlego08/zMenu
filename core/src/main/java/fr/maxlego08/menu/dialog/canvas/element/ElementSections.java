package fr.maxlego08.menu.dialog.canvas.element;

import fr.maxlego08.menu.api.dialog.canvas.CanvasSections;
import fr.maxlego08.menu.api.exception.DialogException;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * Checks shared by the canvas element loaders: the ones of {@link CanvasSections}.
 */
public final class ElementSections {

    private ElementSections() {
    }

    public static void rejectUnknownKeys(@NotNull ConfigurationSection section, @NotNull Set<String> allowed, @NotNull String name, @NotNull String source) {
        CanvasSections.rejectUnknownKeys(section, allowed, name, source);
    }

    public static int requireInt(@NotNull ConfigurationSection section, @NotNull String key, @NotNull String name, @NotNull String source) {
        return CanvasSections.requireInt(section, key, name, source);
    }

    public static @NotNull String requireString(@NotNull ConfigurationSection section, @NotNull String key, @NotNull String name, @NotNull String source) {
        return CanvasSections.requireString(section, key, name, source);
    }

    /**
     * @see CanvasSections#texture(String)
     */
    public static @NotNull String texture(@NotNull String value) {
        return CanvasSections.texture(value);
    }

    public static @NotNull DialogException error(@NotNull String name, @NotNull String source, @NotNull String message) {
        return CanvasSections.error(name, source, message);
    }
}
